package com.creatineapp.android.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatting {
    private val SPANISH_LOCALE: Locale = Locale.forLanguageTag("es-ES")
    private val ENGLISH_LOCALE: Locale = Locale.ENGLISH

    fun localeFor(isEnglish: Boolean): Locale = if (isEnglish) ENGLISH_LOCALE else SPANISH_LOCALE

    fun formatHourMinute(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun weekdayInitial(dayOfWeek: DayOfWeek, isEnglish: Boolean): String = if (isEnglish) {
        when (dayOfWeek) {
            DayOfWeek.MONDAY -> "M"
            DayOfWeek.TUESDAY -> "T"
            DayOfWeek.WEDNESDAY -> "W"
            DayOfWeek.THURSDAY -> "T"
            DayOfWeek.FRIDAY -> "F"
            DayOfWeek.SATURDAY -> "S"
            DayOfWeek.SUNDAY -> "S"
        }
    } else {
        when (dayOfWeek) {
            DayOfWeek.MONDAY -> "L"
            DayOfWeek.TUESDAY -> "M"
            DayOfWeek.WEDNESDAY -> "X"
            DayOfWeek.THURSDAY -> "J"
            DayOfWeek.FRIDAY -> "V"
            DayOfWeek.SATURDAY -> "S"
            DayOfWeek.SUNDAY -> "D"
        }
    }

    fun weekdayHeaders(isEnglish: Boolean): List<String> =
        if (isEnglish) listOf("M", "T", "W", "T", "F", "S", "S")
        else listOf("L", "M", "X", "J", "V", "S", "D")

    fun formatFullDate(date: LocalDate, isEnglish: Boolean): String {
        val locale = localeFor(isEnglish)
        val pattern = if (isEnglish) "EEEE, MMMM d" else "EEEE, d 'de' MMMM"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
            .replaceFirstChar { it.titlecase(locale) }
    }

    fun formatDayMonth(date: LocalDate, isEnglish: Boolean): String {
        val locale = localeFor(isEnglish)
        val pattern = if (isEnglish) "MMMM d" else "d 'de' MMMM"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatMonthYear(month: YearMonth, isEnglish: Boolean): String {
        val locale = localeFor(isEnglish)
        return month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }

    fun formatShortMonthYear(date: LocalDate, isEnglish: Boolean): String {
        val locale = localeFor(isEnglish)
        return date.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
    }

    fun formatNextReminderLabel(
        enabled: Boolean,
        nextReminder: LocalDateTime?,
        today: LocalDate,
        isEnglish: Boolean
    ): String {
        if (!enabled) {
            return if (isEnglish) "Reminders paused" else "Recordatorios pausados"
        }
        if (nextReminder == null) {
            return if (isEnglish) "No active days selected" else "Sin días activos configurados"
        }

        val timeText = formatHourMinute(nextReminder.hour, nextReminder.minute)
        val date = nextReminder.toLocalDate()
        return if (isEnglish) {
            when (date) {
                today -> "Next reminder: today at $timeText"
                today.plusDays(1) -> "Next reminder: tomorrow at $timeText"
                else -> {
                    val dayName = date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", ENGLISH_LOCALE))
                    "Next reminder: $dayName at $timeText"
                }
            }
        } else {
            when (date) {
                today -> "Próximo aviso: hoy a las $timeText"
                today.plusDays(1) -> "Próximo aviso: mañana a las $timeText"
                else -> {
                    val dayName = date.format(DateTimeFormatter.ofPattern("EEEE d", SPANISH_LOCALE))
                    "Próximo aviso: $dayName a las $timeText"
                }
            }
        }
    }
}
