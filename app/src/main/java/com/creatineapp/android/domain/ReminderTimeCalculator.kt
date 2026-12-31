package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.ReminderSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object ReminderTimeCalculator {
    private val MAX_TIME_OF_DAY: LocalTime = LocalTime.of(23, 55)

    fun parseCustomTimes(rawTimes: List<String>): List<LocalTime> {
        return rawTimes.mapNotNull { raw ->
            val trimmed = raw.trim()
            val parts = trimmed.split(":")
            if (parts.size != 2) return@mapNotNull null
            val h = parts[0].toIntOrNull() ?: return@mapNotNull null
            val m = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (h !in 0..23 || m !in 0..59) return@mapNotNull null
            LocalTime.of(h, m)
        }.distinct().sorted()
    }

    fun isPausedOn(settings: ReminderSettings, date: LocalDate): Boolean {
        return date.toString() in settings.pausedDatesIso
    }

    fun computeSnoozeTime(now: LocalDateTime, snoozeMinutes: Int): LocalDateTime {
        return now.plusMinutes(snoozeMinutes.coerceIn(1, 180).toLong())
    }

    fun applyLoadingTransitionIfNeeded(
        settings: ReminderSettings,
        today: LocalDate
    ): ReminderSettings {
        if (settings.dosePhase != DosePhase.LOADING || !settings.autoSwitchToMaintenance) {
            return settings
        }
        val startIso = settings.loadingStartDateIso ?: return settings
        val startDate = runCatching { LocalDate.parse(startIso) }.getOrNull() ?: return settings
        val elapsedDays = ChronoUnit.DAYS.between(startDate, today)
        return if (elapsedDays >= settings.loadingDurationDays.coerceIn(2, 30)) {
            val firstCustom = parseCustomTimes(settings.customReminderTimes).firstOrNull()
            settings.copy(
                dosePhase = DosePhase.MAINTENANCE,
                dosesPerDay = 1,
                loadingStartDateIso = null,
                customReminderTimes = emptyList(),
                reminderHour = firstCustom?.hour ?: settings.reminderHour,
                reminderMinute = firstCustom?.minute ?: settings.reminderMinute
            )
        } else {
            settings
        }
    }

    fun scheduledTimesForDate(settings: ReminderSettings, date: LocalDate): List<LocalDateTime> {
        if (date.dayOfWeek.value !in settings.activeDays) return emptyList()

        if (settings.customReminderTimes.isNotEmpty()) {
            val customTimes = parseCustomTimes(settings.customReminderTimes)
            if (customTimes.isNotEmpty()) {
                return customTimes.take(8).map { date.atTime(it) }
            }
        }

        val baseHour = settings.reminderHour.coerceIn(0, 23)
        val baseMinute = settings.reminderMinute.coerceIn(0, 59)
        val startDateTime = date.atTime(baseHour, baseMinute)
        val doses = settings.effectiveDosesPerDay

        if (doses <= 1) return listOf(startDateTime)

        val intervalHours = settings.loadingIntervalHours.coerceIn(1, 12).toLong()
        val slots = mutableListOf<LocalDateTime>()
        for (i in 0 until doses) {
            val candidate = startDateTime.plusHours(intervalHours * i)
            val clamped = if (candidate.toLocalDate().isAfter(date) || candidate.toLocalTime().isAfter(MAX_TIME_OF_DAY)) {
                date.atTime(MAX_TIME_OF_DAY)
            } else {
                candidate
            }
            if (slots.lastOrNull() != clamped) {
                slots.add(clamped)
            }
        }
        return slots
    }

    fun nextScheduledReminder(
        settings: ReminderSettings,
        now: LocalDateTime,
        todayTakenDoses: Int
    ): LocalDateTime? {
        if (!settings.enabled || settings.activeDays.isEmpty()) return null

        val today = now.toLocalDate()
        val effectiveDoses = settings.effectiveDosesPerDay

        if (!isPausedOn(settings, today) &&
            today.dayOfWeek.value in settings.activeDays &&
            todayTakenDoses < effectiveDoses
        ) {
            val todaySlots = scheduledTimesForDate(settings, today)
            val startIndex = todayTakenDoses.coerceIn(0, todaySlots.size)
            for (i in startIndex until todaySlots.size) {
                val slot = todaySlots[i]
                if (slot.isAfter(now)) {
                    return slot
                }
            }
        }

        for (offset in 1L..95L) {
            val candidateDate = today.plusDays(offset)
            if (isPausedOn(settings, candidateDate)) continue
            val slots = scheduledTimesForDate(settings, candidateDate)
            if (slots.isNotEmpty()) {
                return slots.first()
            }
        }

        return null
    }

    fun nextSmartNagTime(
        settings: ReminderSettings,
        now: LocalDateTime,
        todayTakenDoses: Int,
        todayNagCount: Int
    ): LocalDateTime? {
        if (!settings.enabled || !settings.smartNagEnabled) return null
        if (isPausedOn(settings, now.toLocalDate())) return null
        if (todayTakenDoses >= settings.effectiveDosesPerDay) return null
        if (todayNagCount >= settings.smartNagMaxCount) return null

        val interval = settings.smartNagIntervalMinutes.coerceAtLeast(1).toLong()
        val candidate = now.plusMinutes(interval)
        if (candidate.toLocalDate() != now.toLocalDate()) return null

        if (settings.quietHoursEnabled) {
            val quietStart = LocalTime.of(
                settings.quietStartHour.coerceIn(0, 23),
                settings.quietStartMinute.coerceIn(0, 59)
            )
            if (!candidate.toLocalTime().isBefore(quietStart)) {
                return null
            }
        }

        return candidate
    }
}
