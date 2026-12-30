package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.Achievement
import com.creatineapp.android.domain.model.AchievementId
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.CreatineMetrics
import com.creatineapp.android.domain.model.DayStatus
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.WeeklyAdherencePoint
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

object MetricsCalculator {

    fun estimatedDaysRemaining(stockRemainingGrams: Double, dailyGramsTarget: Double): Int {
        return if (dailyGramsTarget > 0.0) {
            floor(stockRemainingGrams.coerceAtLeast(0.0) / dailyGramsTarget).toInt()
        } else {
            0
        }
    }

    fun dayStatus(
        date: LocalDate,
        today: LocalDate,
        recordsByDate: Map<LocalDate, List<IntakeRecord>>,
        settings: ReminderSettings,
        earliestRecordDate: LocalDate? = null
    ): DayStatus {
        if (date.isAfter(today)) return DayStatus.FUTURE

        val dayRecords = recordsByDate[date].orEmpty()
        val count = dayRecords.size
        val target = dayRecords.lastOrNull()?.targetDosesForDay?.coerceAtLeast(1)
            ?: settings.effectiveDosesPerDay

        return when {
            count >= target && count > 0 -> DayStatus.COMPLETED
            count > 0 -> DayStatus.PARTIAL
            date.dayOfWeek.value !in settings.activeDays -> DayStatus.REST_DAY
            date.toString() in settings.pausedDatesIso -> DayStatus.REST_DAY
            earliestRecordDate != null && date.isBefore(earliestRecordDate) -> DayStatus.REST_DAY
            date == today -> DayStatus.PENDING
            else -> DayStatus.MISSED
        }
    }

    fun calculate(
        records: List<IntakeRecord>,
        settings: ReminderSettings,
        today: LocalDate = LocalDate.now(),
        containerHistory: List<ContainerHistoryEntry> = emptyList(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        isEnglish: Boolean = false
    ): CreatineMetrics {
        val recordsByDate = records.groupBy { it.date }
        val earliestDate = records.minOfOrNull { it.date }

        val todayRecords = recordsByDate[today].orEmpty()
        val todayTakenDoses = todayRecords.size
        val todayTargetDoses = todayRecords.lastOrNull()?.targetDosesForDay?.coerceAtLeast(1)
            ?: settings.effectiveDosesPerDay
        val todayGramsTaken = todayRecords.sumOf { it.grams }
        val todayTargetGrams = settings.dailyGramsTarget

        val currentStreak = calculateCurrentStreak(recordsByDate, settings, today, earliestDate)
        val bestStreak = calculateBestStreak(recordsByDate, settings, today, earliestDate)

        val adherence7Days = if (earliestDate == null || earliestDate.isAfter(today)) {
            0f
        } else {
            val start7 = maxOf(today.minusDays(6), earliestDate)
            calculateAdherence(
                start = start7,
                end = today,
                today = today,
                recordsByDate = recordsByDate,
                settings = settings
            )
        }
        val adherence30Days = if (earliestDate == null || earliestDate.isAfter(today)) {
            0f
        } else {
            val start30 = maxOf(today.minusDays(29), earliestDate)
            calculateAdherence(
                start = start30,
                end = today,
                today = today,
                recordsByDate = recordsByDate,
                settings = settings
            )
        }
        val adherenceAllTime = if (earliestDate == null || earliestDate.isAfter(today)) {
            0f
        } else {
            calculateAdherence(
                start = earliestDate,
                end = today,
                today = today,
                recordsByDate = recordsByDate,
                settings = settings
            )
        }

        val totalCompletedDays = recordsByDate.count { (date, dayRecords) ->
            val target = dayRecords.lastOrNull()?.targetDosesForDay?.coerceAtLeast(1)
                ?: settings.effectiveDosesPerDay
            !date.isAfter(today) && dayRecords.size >= target && dayRecords.isNotEmpty()
        }

        val totalGramsConsumed = records.sumOf { it.grams }
        val totalDosesLogged = records.size

        val estimatedDaysRemaining = estimatedDaysRemaining(
            stockRemainingGrams = settings.stockRemainingGrams,
            dailyGramsTarget = settings.dailyGramsTarget
        )
        val isLowStock = settings.stockEnabled &&
            settings.stockRemainingGrams <= settings.lowStockThresholdGrams

        val averageIntakeTime = calculateAverageIntakeTime(records, today, zoneId)
        val suggestedReminderTime = calculateSuggestedReminderTime(averageIntakeTime, settings)
        val weeklyAdherence = calculateWeeklyAdherence(recordsByDate, settings, today, isEnglish)
        val achievements = calculateAchievements(
            totalDosesLogged = totalDosesLogged,
            bestStreak = bestStreak,
            totalCompletedDays = totalCompletedDays,
            totalGramsConsumed = totalGramsConsumed,
            containersFinished = containerHistory.size
        )

        val (loadingDayNumber, loadingDaysRemaining) = if (
            settings.dosePhase == DosePhase.LOADING && settings.loadingStartDateIso != null
        ) {
            val startDate = runCatching { LocalDate.parse(settings.loadingStartDateIso) }.getOrNull()
            if (startDate != null) {
                val duration = settings.loadingDurationDays.coerceIn(2, 14)
                val dayNum = (ChronoUnit.DAYS.between(startDate, today).toInt() + 1).coerceIn(1, duration)
                val remaining = (duration - dayNum + 1).coerceAtLeast(0)
                dayNum to remaining
            } else {
                null to null
            }
        } else {
            null to null
        }

        return CreatineMetrics(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            adherence7Days = adherence7Days,
            adherence30Days = adherence30Days,
            adherenceAllTime = adherenceAllTime,
            totalCompletedDays = totalCompletedDays,
            totalGramsConsumed = totalGramsConsumed,
            totalDosesLogged = totalDosesLogged,
            estimatedDaysRemaining = estimatedDaysRemaining,
            isLowStock = isLowStock,
            todayTakenDoses = todayTakenDoses,
            todayTargetDoses = todayTargetDoses,
            todayGramsTaken = todayGramsTaken,
            todayTargetGrams = todayTargetGrams,
            averageIntakeTime = averageIntakeTime,
            suggestedReminderTime = suggestedReminderTime,
            weeklyAdherence = weeklyAdherence,
            achievements = achievements,
            loadingDayNumber = loadingDayNumber,
            loadingDaysRemaining = loadingDaysRemaining,
            isPausedToday = ReminderTimeCalculator.isPausedOn(settings, today)
        )
    }

    private fun calculateAverageIntakeTime(
        records: List<IntakeRecord>,
        today: LocalDate,
        zoneId: ZoneId
    ): LocalTime? {
        val windowStart = today.minusDays(29)
        val recent = records.filter { !it.date.isBefore(windowStart) && !it.date.isAfter(today) }
        if (recent.size < 3) return null

        val avgMinutes = recent.map { rec ->
            val time = Instant.ofEpochMilli(rec.timestampEpochMillis).atZone(zoneId).toLocalTime()
            time.hour * 60 + time.minute
        }.average().roundToInt().coerceIn(0, 23 * 60 + 59)

        return LocalTime.of(avgMinutes / 60, avgMinutes % 60)
    }

    private fun calculateSuggestedReminderTime(
        averageTime: LocalTime?,
        settings: ReminderSettings
    ): LocalTime? {
        if (averageTime == null) return null
        val avgMin = averageTime.hour * 60 + averageTime.minute
        val configuredMin = settings.reminderHour.coerceIn(0, 23) * 60 +
            settings.reminderMinute.coerceIn(0, 59)
        val diff = abs(avgMin - configuredMin)
        val circularDiff = minOf(diff, 24 * 60 - diff)
        if (circularDiff < 45) return null

        val roundedMin = (((avgMin + 7) / 15) * 15) % (24 * 60)
        return LocalTime.of(roundedMin / 60, roundedMin % 60)
    }

    private fun calculateWeeklyAdherence(
        recordsByDate: Map<LocalDate, List<IntakeRecord>>,
        settings: ReminderSettings,
        today: LocalDate,
        isEnglish: Boolean
    ): List<WeeklyAdherencePoint> {
        val currentWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val points = mutableListOf<WeeklyAdherencePoint>()
        for (weeksAgo in 7L downTo 0L) {
            val monday = currentWeekMonday.minusWeeks(weeksAgo)
            val sunday = monday.plusDays(6)
            val end = if (sunday.isAfter(today)) today else sunday

            var numerator = 0f
            var activeDays = 0
            var completedDays = 0
            var cursor = monday
            while (!cursor.isAfter(end)) {
                val status = dayStatus(cursor, today, recordsByDate, settings)
                val dayRecords = recordsByDate[cursor].orEmpty()
                val target = dayRecords.lastOrNull()?.targetDosesForDay?.coerceAtLeast(1)
                    ?: settings.effectiveDosesPerDay

                when (status) {
                    DayStatus.COMPLETED -> {
                        activeDays++
                        completedDays++
                        numerator += 1f
                    }
                    DayStatus.PARTIAL -> {
                        activeDays++
                        numerator += dayRecords.size.coerceAtMost(target).toFloat() / target.toFloat()
                    }
                    DayStatus.MISSED -> {
                        activeDays++
                    }
                    DayStatus.REST_DAY, DayStatus.PENDING, DayStatus.FUTURE -> Unit
                }
                cursor = cursor.plusDays(1)
            }

            val percent = if (activeDays > 0) {
                ((numerator / activeDays.toFloat()) * 100f).coerceIn(0f, 100f)
            } else {
                0f
            }
            val label = if (weeksAgo == 0L) {
                if (isEnglish) "Now" else "Actual"
            } else {
                "${monday.dayOfMonth}/${monday.monthValue}"
            }
            points.add(
                WeeklyAdherencePoint(
                    weekLabel = label,
                    adherencePercent = percent,
                    completedDays = completedDays,
                    activeDays = activeDays
                )
            )
        }
        return points
    }

    private fun calculateAchievements(
        totalDosesLogged: Int,
        bestStreak: Int,
        totalCompletedDays: Int,
        totalGramsConsumed: Double,
        containersFinished: Int
    ): List<Achievement> {
        val gramsInt = floor(totalGramsConsumed).toInt()
        return listOf(
            Achievement(
                id = AchievementId.FIRST_DOSE,
                title = "Primer paso",
                description = "Registra tu primera toma",
                unlocked = totalDosesLogged >= 1,
                currentProgress = totalDosesLogged.coerceAtMost(1),
                targetProgress = 1
            ),
            Achievement(
                id = AchievementId.WEEK_PERFECT,
                title = "Semana perfecta",
                description = "7 días de racha seguida",
                unlocked = bestStreak >= 7,
                currentProgress = bestStreak.coerceAtMost(7),
                targetProgress = 7
            ),
            Achievement(
                id = AchievementId.MONTH_TITAN,
                title = "Titán mensual",
                description = "30 días de racha seguida",
                unlocked = bestStreak >= 30,
                currentProgress = bestStreak.coerceAtMost(30),
                targetProgress = 30
            ),
            Achievement(
                id = AchievementId.CENTURION,
                title = "Centurión",
                description = "100 días cumplidos",
                unlocked = totalCompletedDays >= 100,
                currentProgress = totalCompletedDays.coerceAtMost(100),
                targetProgress = 100
            ),
            Achievement(
                id = AchievementId.HALF_KILO,
                title = "Medio kilo",
                description = "500 g acumulados",
                unlocked = totalGramsConsumed >= 500.0,
                currentProgress = gramsInt.coerceAtMost(500),
                targetProgress = 500
            ),
            Achievement(
                id = AchievementId.FIRST_TUB,
                title = "Bote liquidado",
                description = "Termina tu primer bote",
                unlocked = containersFinished >= 1,
                currentProgress = containersFinished.coerceAtMost(1),
                targetProgress = 1
            )
        )
    }

    private fun calculateCurrentStreak(
        recordsByDate: Map<LocalDate, List<IntakeRecord>>,
        settings: ReminderSettings,
        today: LocalDate,
        earliestDate: LocalDate?
    ): Int {
        if (earliestDate == null) return 0

        val todayStatus = dayStatus(today, today, recordsByDate, settings)
        var cursor: LocalDate = if (todayStatus == DayStatus.COMPLETED) {
            today
        } else {
            today.minusDays(1)
        }

        var streak = 0
        while (!cursor.isBefore(earliestDate)) {
            when (dayStatus(cursor, today, recordsByDate, settings)) {
                DayStatus.COMPLETED -> streak++
                DayStatus.REST_DAY -> Unit
                DayStatus.MISSED, DayStatus.PARTIAL, DayStatus.PENDING, DayStatus.FUTURE -> break
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun calculateBestStreak(
        recordsByDate: Map<LocalDate, List<IntakeRecord>>,
        settings: ReminderSettings,
        today: LocalDate,
        earliestDate: LocalDate?
    ): Int {
        if (earliestDate == null || earliestDate.isAfter(today)) return 0

        var best = 0
        var running = 0
        var cursor: LocalDate = earliestDate
        while (!cursor.isAfter(today)) {
            when (dayStatus(cursor, today, recordsByDate, settings)) {
                DayStatus.COMPLETED -> {
                    running++
                    if (running > best) best = running
                }
                DayStatus.REST_DAY -> Unit
                DayStatus.MISSED, DayStatus.PARTIAL -> {
                    if (cursor != today) {
                        running = 0
                    }
                }
                DayStatus.PENDING, DayStatus.FUTURE -> Unit
            }
            cursor = cursor.plusDays(1)
        }
        return best
    }

    private fun calculateAdherence(
        start: LocalDate,
        end: LocalDate,
        today: LocalDate,
        recordsByDate: Map<LocalDate, List<IntakeRecord>>,
        settings: ReminderSettings
    ): Float {
        if (start.isAfter(end)) return 0f

        var numerator = 0f
        var denominator = 0
        var cursor = start
        while (!cursor.isAfter(end)) {
            val status = dayStatus(cursor, today, recordsByDate, settings)
            val dayRecords = recordsByDate[cursor].orEmpty()
            val target = dayRecords.lastOrNull()?.targetDosesForDay?.coerceAtLeast(1)
                ?: settings.effectiveDosesPerDay

            val shouldInclude = when (status) {
                DayStatus.COMPLETED, DayStatus.PARTIAL, DayStatus.MISSED -> true
                DayStatus.REST_DAY, DayStatus.PENDING, DayStatus.FUTURE -> false
            }

            if (shouldInclude) {
                denominator++
                numerator += dayRecords.size.coerceAtMost(target).toFloat() / target.toFloat()
            }
            cursor = cursor.plusDays(1)
        }

        if (denominator == 0) return 0f
        return ((numerator / denominator.toFloat()) * 100f).coerceIn(0f, 100f)
    }
}
