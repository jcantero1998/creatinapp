package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.formatGrams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

class DateFormattingTest {

    @Test
    fun `AppLanguage resolves English and Spanish properly`() {
        assertFalse(AppLanguage.SPANISH.isEnglish(Locale.ENGLISH))
        assertTrue(AppLanguage.ENGLISH.isEnglish(Locale.forLanguageTag("es-ES")))
        assertFalse(AppLanguage.SYSTEM.isEnglish(Locale.forLanguageTag("es-MX")))
        assertTrue(AppLanguage.SYSTEM.isEnglish(Locale.US))
    }

    @Test
    fun `formatGrams uses comma in Spanish and dot in English`() {
        assertEquals("5", formatGrams(5.0, isEnglish = false))
        assertEquals("5", formatGrams(5.0, isEnglish = true))
        assertEquals("3,5", formatGrams(3.5, isEnglish = false))
        assertEquals("3.5", formatGrams(3.5, isEnglish = true))
    }

    @Test
    fun `formatHourMinute pads and clamps correctly`() {
        assertEquals("09:05", DateFormatting.formatHourMinute(9, 5))
        assertEquals("23:59", DateFormatting.formatHourMinute(27, 88))
        assertEquals("00:00", DateFormatting.formatHourMinute(-1, -5))
    }

    @Test
    fun `weekday initials differ between Spanish and English`() {
        assertEquals("X", DateFormatting.weekdayInitial(DayOfWeek.WEDNESDAY, isEnglish = false))
        assertEquals("W", DateFormatting.weekdayInitial(DayOfWeek.WEDNESDAY, isEnglish = true))
        assertEquals(listOf("L", "M", "X", "J", "V", "S", "D"), DateFormatting.weekdayHeaders(false))
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), DateFormatting.weekdayHeaders(true))
    }

    @Test
    fun `formatNextReminderLabel covers all states in both languages`() {
        val today = LocalDate.of(2026, 12, 29)
        assertEquals("Recordatorios pausados", DateFormatting.formatNextReminderLabel(false, null, today, false))
        assertEquals("Reminders paused", DateFormatting.formatNextReminderLabel(false, null, today, true))

        assertEquals("Sin días activos configurados", DateFormatting.formatNextReminderLabel(true, null, today, false))
        assertEquals("No active days selected", DateFormatting.formatNextReminderLabel(true, null, today, true))

        val sameDay = LocalDateTime.of(2026, 12, 29, 9, 0)
        assertEquals("Próximo aviso: hoy a las 09:00", DateFormatting.formatNextReminderLabel(true, sameDay, today, false))
        assertEquals("Next reminder: today at 09:00", DateFormatting.formatNextReminderLabel(true, sameDay, today, true))

        val tomorrow = LocalDateTime.of(2026, 12, 30, 8, 30)
        assertEquals("Próximo aviso: mañana a las 08:30", DateFormatting.formatNextReminderLabel(true, tomorrow, today, false))
        assertEquals("Next reminder: tomorrow at 08:30", DateFormatting.formatNextReminderLabel(true, tomorrow, today, true))

        val later = LocalDateTime.of(2027, 1, 2, 10, 15)
        assertTrue(DateFormatting.formatNextReminderLabel(true, later, today, false).contains("10:15"))
        assertTrue(DateFormatting.formatNextReminderLabel(true, later, today, true).contains("10:15"))
    }
}
