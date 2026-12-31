package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderTimeCalculatorTest {

    @Test
    fun `nextScheduledReminder picks today when before scheduled time`() {
        val settings = ReminderSettings(reminderHour = 9, reminderMinute = 30)
        val now = LocalDateTime.of(2026, 12, 29, 8, 15)
        val next = ReminderTimeCalculator.nextScheduledReminder(settings, now, todayTakenDoses = 0)
        assertEquals(LocalDateTime.of(2026, 12, 29, 9, 30), next)
    }

    @Test
    fun `nextScheduledReminder skips to next day after dose taken or time passed`() {
        val settings = ReminderSettings(reminderHour = 9, reminderMinute = 0)
        val now = LocalDateTime.of(2026, 12, 29, 10, 0)
        val next = ReminderTimeCalculator.nextScheduledReminder(settings, now, todayTakenDoses = 0)
        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), next)

        val earlyButTaken = LocalDateTime.of(2026, 12, 29, 7, 0)
        val nextAfterTaken = ReminderTimeCalculator.nextScheduledReminder(settings, earlyButTaken, todayTakenDoses = 1)
        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), nextAfterTaken)
    }

    @Test
    fun `nextScheduledReminder skips inactive days`() {
        // 2026-12-25 is Friday (5). Skip Sat (6) and Sun (7) -> Monday 2026-12-28
        val settings = ReminderSettings(
            reminderHour = 8,
            reminderMinute = 0,
            activeDays = setOf(1, 2, 3, 4, 5)
        )
        val fridayAfter = LocalDateTime.of(2026, 12, 25, 11, 0)
        val next = ReminderTimeCalculator.nextScheduledReminder(settings, fridayAfter, todayTakenDoses = 0)
        assertEquals(LocalDateTime.of(2026, 12, 28, 8, 0), next)
    }

    @Test
    fun `loading phase clamps slots past midnight and deduplicates`() {
        val settings = ReminderSettings(
            reminderHour = 16,
            reminderMinute = 0,
            dosePhase = DosePhase.LOADING,
            dosesPerDay = 4,
            loadingIntervalHours = 4
        )
        val slots = ReminderTimeCalculator.scheduledTimesForDate(settings, LocalDate.of(2026, 12, 29))
        assertEquals(
            listOf(
                LocalDateTime.of(2026, 12, 29, 16, 0),
                LocalDateTime.of(2026, 12, 29, 20, 0),
                LocalDateTime.of(2026, 12, 29, 23, 55)
            ),
            slots
        )
    }

    @Test
    fun `nextSmartNagTime respects max count, taken doses, and midnight cutoff`() {
        val settings = ReminderSettings(
            smartNagEnabled = true,
            smartNagIntervalMinutes = 30,
            smartNagMaxCount = 3
        )
        val now = LocalDateTime.of(2026, 12, 29, 9, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 9, 30),
            ReminderTimeCalculator.nextSmartNagTime(settings, now, todayTakenDoses = 0, todayNagCount = 0)
        )
        assertNull(
            ReminderTimeCalculator.nextSmartNagTime(settings, now, todayTakenDoses = 0, todayNagCount = 3)
        )
        assertNull(
            ReminderTimeCalculator.nextSmartNagTime(settings, now, todayTakenDoses = 1, todayNagCount = 0)
        )

        val lateNight = LocalDateTime.of(2026, 12, 29, 23, 45)
        assertNull(
            ReminderTimeCalculator.nextSmartNagTime(settings, lateNight, todayTakenDoses = 0, todayNagCount = 0)
        )
    }

    @Test
    fun `returns null when disabled or no active days`() {
        val now = LocalDateTime.of(2026, 12, 29, 8, 0)
        assertNull(ReminderTimeCalculator.nextScheduledReminder(ReminderSettings(enabled = false), now, 0))
        assertNull(ReminderTimeCalculator.nextScheduledReminder(ReminderSettings(activeDays = emptySet()), now, 0))
    }

    @Test
    fun `quiet hours stop smart nag at configured cutoff`() {
        val settings = ReminderSettings(
            smartNagEnabled = true,
            smartNagIntervalMinutes = 30,
            smartNagMaxCount = 6,
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0
        )
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 21, 50),
            ReminderTimeCalculator.nextSmartNagTime(settings, LocalDateTime.of(2026, 12, 29, 21, 20), 0, 0)
        )
        assertNull(
            ReminderTimeCalculator.nextSmartNagTime(settings, LocalDateTime.of(2026, 12, 29, 21, 35), 0, 0)
        )
        // With quiet hours disabled, 22:05 is allowed
        val noQuiet = settings.copy(quietHoursEnabled = false)
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 22, 5),
            ReminderTimeCalculator.nextSmartNagTime(noQuiet, LocalDateTime.of(2026, 12, 29, 21, 35), 0, 0)
        )
    }

    @Test
    fun `nextScheduledReminder skips paused dates and resumes after pause`() {
        val settings = ReminderSettings(
            reminderHour = 9,
            reminderMinute = 0,
            pausedDatesIso = setOf("2026-12-29", "2026-12-30", "2026-12-31")
        )
        val now = LocalDateTime.of(2026, 12, 29, 8, 0)
        assertEquals(
            LocalDateTime.of(2027, 1, 1, 9, 0),
            ReminderTimeCalculator.nextScheduledReminder(settings, now, 0)
        )
        assertNull(ReminderTimeCalculator.nextSmartNagTime(settings, now, 0, 0))
    }

    @Test
    fun `loading phase auto-transitions to maintenance after configured days`() {
        val loading = ReminderSettings(
            dosePhase = DosePhase.LOADING,
            dosesPerDay = 4,
            loadingStartDateIso = "2026-12-20",
            loadingDurationDays = 5,
            autoSwitchToMaintenance = true
        )
        val day4 = ReminderTimeCalculator.applyLoadingTransitionIfNeeded(loading, LocalDate.of(2026, 12, 24))
        assertEquals(DosePhase.LOADING, day4.dosePhase)

        val day6 = ReminderTimeCalculator.applyLoadingTransitionIfNeeded(loading, LocalDate.of(2026, 12, 25))
        assertEquals(DosePhase.MAINTENANCE, day6.dosePhase)
        assertEquals(1, day6.effectiveDosesPerDay)
        assertNull(day6.loadingStartDateIso)
    }

    @Test
    fun `loading phase picks next slot after taken doses and respects autoSwitch false`() {
        val loading = ReminderSettings(
            reminderHour = 9,
            reminderMinute = 0,
            dosePhase = DosePhase.LOADING,
            dosesPerDay = 4,
            loadingIntervalHours = 4,
            loadingStartDateIso = "2026-12-01",
            loadingDurationDays = 5,
            autoSwitchToMaintenance = false
        )
        val now = LocalDateTime.of(2026, 12, 29, 10, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 13, 0),
            ReminderTimeCalculator.nextScheduledReminder(loading, now, todayTakenDoses = 1)
        )
        assertEquals(
            DosePhase.LOADING,
            ReminderTimeCalculator.applyLoadingTransitionIfNeeded(loading, now.toLocalDate()).dosePhase
        )

        // All 95+ upcoming days paused -> null
        val allPausedDates = (0L..100L).map { now.toLocalDate().plusDays(it).toString() }.toSet()
        assertNull(
            ReminderTimeCalculator.nextScheduledReminder(loading.copy(pausedDatesIso = allPausedDates), now, 0)
        )
    }

    @Test
    fun `customReminderTimes sorts, deduplicates, and drives daily slots`() {
        val settings = ReminderSettings(
            customReminderTimes = listOf("20:30", "08:15", "14:00", "08:15", "invalid")
        )
        val date = LocalDate.of(2026, 12, 29)
        assertEquals(
            listOf(
                LocalDateTime.of(2026, 12, 29, 8, 15),
                LocalDateTime.of(2026, 12, 29, 14, 0),
                LocalDateTime.of(2026, 12, 29, 20, 30)
            ),
            ReminderTimeCalculator.scheduledTimesForDate(settings, date)
        )
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 14, 0),
            ReminderTimeCalculator.nextScheduledReminder(
                settings,
                LocalDateTime.of(2026, 12, 29, 9, 0),
                todayTakenDoses = 1
            )
        )
    }

    @Test
    fun `loading transition clears multi-slot customReminderTimes and preserves first time`() {
        val settings = ReminderSettings(
            dosePhase = DosePhase.LOADING,
            loadingStartDateIso = "2026-12-20",
            loadingDurationDays = 5,
            autoSwitchToMaintenance = true,
            customReminderTimes = listOf("08:30", "13:00", "18:00", "21:30")
        )
        val transitioned = ReminderTimeCalculator.applyLoadingTransitionIfNeeded(
            settings,
            LocalDate.of(2026, 12, 25)
        )
        assertEquals(DosePhase.MAINTENANCE, transitioned.dosePhase)
        assertTrue(transitioned.customReminderTimes.isEmpty())
        assertEquals(8, transitioned.reminderHour)
        assertEquals(30, transitioned.reminderMinute)
    }

    @Test
    fun `computeSnoozeTime respects 1 to 180 minute range and clamps out-of-range values`() {
        val base = LocalDateTime.of(2026, 12, 31, 9, 0)
        assertEquals(LocalDateTime.of(2026, 12, 31, 9, 1), ReminderTimeCalculator.computeSnoozeTime(base, 1))
        assertEquals(LocalDateTime.of(2026, 12, 31, 9, 15), ReminderTimeCalculator.computeSnoozeTime(base, 15))
        assertEquals(LocalDateTime.of(2026, 12, 31, 12, 0), ReminderTimeCalculator.computeSnoozeTime(base, 180))
        assertEquals(LocalDateTime.of(2026, 12, 31, 9, 1), ReminderTimeCalculator.computeSnoozeTime(base, 0))
        assertEquals(LocalDateTime.of(2026, 12, 31, 12, 0), ReminderTimeCalculator.computeSnoozeTime(base, 999))
    }
}
