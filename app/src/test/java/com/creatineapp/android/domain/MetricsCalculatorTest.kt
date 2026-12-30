package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.AchievementId
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.DayStatus
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class MetricsCalculatorTest {

    private fun record(date: LocalDate, grams: Double = 5.0, targetDoses: Int = 1, id: String = "${date}_$grams") =
        IntakeRecord(
            id = id,
            date = date,
            timestampEpochMillis = 1_700_000_000_000L,
            grams = grams,
            targetDosesForDay = targetDoses
        )

    @Test
    fun `streak includes today when completed`() {
        val today = LocalDate.of(2026, 12, 29)
        val records = listOf(
            record(today.minusDays(2)),
            record(today.minusDays(1)),
            record(today)
        )
        val metrics = MetricsCalculator.calculate(records, ReminderSettings(), today)
        assertEquals(3, metrics.currentStreak)
        assertEquals(3, metrics.bestStreak)
        assertEquals(15.0, metrics.totalGramsConsumed, 0.001)
    }

    @Test
    fun `streak preserved when today is still pending`() {
        val today = LocalDate.of(2026, 12, 29)
        val records = listOf(
            record(today.minusDays(3)),
            record(today.minusDays(2)),
            record(today.minusDays(1))
        )
        val metrics = MetricsCalculator.calculate(records, ReminderSettings(), today)
        assertEquals(3, metrics.currentStreak)
        assertEquals(3, metrics.bestStreak)
        // Today pending should not penalize 7-day adherence
        assertEquals(100f, metrics.adherence7Days, 0.01f)
    }

    @Test
    fun `streak skips rest days without breaking`() {
        // 2026-12-28 Mon, 2026-12-27 Sun (rest), 2026-12-26 Sat (rest), 2026-12-25 Fri
        val monday = LocalDate.of(2026, 12, 28)
        val settings = ReminderSettings(activeDays = setOf(1, 2, 3, 4, 5))
        val records = listOf(
            record(LocalDate.of(2026, 12, 25)),
            record(monday)
        )
        val metrics = MetricsCalculator.calculate(records, settings, monday)
        assertEquals(2, metrics.currentStreak)
        assertEquals(2, metrics.bestStreak)
        assertEquals(100f, metrics.adherence7Days, 0.01f)
    }

    @Test
    fun `streak resets on missed active day and tracks best streak`() {
        val today = LocalDate.of(2026, 12, 29)
        val records = listOf(
            // Earlier 4-day streak
            record(today.minusDays(9)),
            record(today.minusDays(8)),
            record(today.minusDays(7)),
            record(today.minusDays(6)),
            // Gap on minusDays(5)
            record(today.minusDays(4)),
            record(today.minusDays(3)),
            // Gap on minusDays(2)
            record(today.minusDays(1)),
            record(today)
        )
        val metrics = MetricsCalculator.calculate(records, ReminderSettings(), today)
        assertEquals(2, metrics.currentStreak)
        assertEquals(4, metrics.bestStreak)
    }

    @Test
    fun `dayStatus handles partial loading, rest day, pending, missed, future`() {
        val today = LocalDate.of(2026, 12, 29) // Tuesday (2)
        val settings = ReminderSettings(
            activeDays = setOf(1, 2, 3, 4, 5),
            dosePhase = DosePhase.LOADING,
            dosesPerDay = 4
        )
        val sunday = LocalDate.of(2026, 12, 27)
        val monday = LocalDate.of(2026, 12, 28)
        val friday = LocalDate.of(2026, 12, 25)
        val recordsByDate = mapOf(
            monday to listOf(
                record(monday, targetDoses = 4, id = "1"),
                record(monday, targetDoses = 4, id = "2")
            )
        )

        assertEquals(DayStatus.PARTIAL, MetricsCalculator.dayStatus(monday, today, recordsByDate, settings))
        assertEquals(DayStatus.REST_DAY, MetricsCalculator.dayStatus(sunday, today, recordsByDate, settings))
        assertEquals(DayStatus.MISSED, MetricsCalculator.dayStatus(friday, today, recordsByDate, settings))
        assertEquals(DayStatus.PENDING, MetricsCalculator.dayStatus(today, today, recordsByDate, settings))
        assertEquals(DayStatus.FUTURE, MetricsCalculator.dayStatus(today.plusDays(1), today, recordsByDate, settings))
    }

    @Test
    fun `partial loading day counts proportionally in adherence`() {
        val today = LocalDate.of(2026, 12, 29)
        val settings = ReminderSettings(dosePhase = DosePhase.LOADING, dosesPerDay = 4, gramsPerDose = 5.0)
        val records = listOf(
            record(today, grams = 5.0, targetDoses = 4, id = "1"),
            record(today, grams = 5.0, targetDoses = 4, id = "2")
        )
        val metrics = MetricsCalculator.calculate(records, settings, today)
        assertEquals(50f, metrics.adherence7Days, 0.01f)
        assertEquals(50f, metrics.adherenceAllTime, 0.01f)
        assertEquals(0, metrics.totalCompletedDays)
        assertEquals(2, metrics.todayTakenDoses)
        assertEquals(4, metrics.todayTargetDoses)
    }

    @Test
    fun `stock metrics compute days remaining and low stock flag`() {
        val settings = ReminderSettings(
            stockEnabled = true,
            gramsPerDose = 5.0,
            stockRemainingGrams = 42.0,
            lowStockThresholdGrams = 50.0
        )
        val metrics = MetricsCalculator.calculate(emptyList(), settings)
        assertEquals(8, metrics.estimatedDaysRemaining)
        assertTrue(metrics.isLowStock)

        val disabledStock = settings.copy(stockEnabled = false)
        assertFalse(MetricsCalculator.calculate(emptyList(), disabledStock).isLowStock)
    }

    @Test
    fun `paused dates preserve streak and do not penalize adherence`() {
        val today = LocalDate.of(2026, 12, 29)
        val settings = ReminderSettings(
            pausedDatesIso = setOf(
                today.minusDays(2).toString(),
                today.minusDays(1).toString()
            )
        )
        val records = listOf(
            record(today.minusDays(3)),
            record(today)
        )
        val metrics = MetricsCalculator.calculate(records, settings, today)
        assertEquals(2, metrics.currentStreak)
        assertEquals(100f, metrics.adherence7Days, 0.01f)
    }

    @Test
    fun `average intake time and smart reminder suggestion work accurately`() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 29)
        fun recAt(dayOffset: Long, hour: Int, minute: Int) = IntakeRecord(
            id = "r-$dayOffset",
            date = today.minusDays(dayOffset),
            timestampEpochMillis = today.minusDays(dayOffset)
                .atTime(LocalTime.of(hour, minute))
                .atZone(zone)
                .toInstant()
                .toEpochMilli(),
            grams = 5.0,
            targetDosesForDay = 1
        )

        val records = listOf(
            recAt(1, 10, 20),
            recAt(2, 10, 35),
            recAt(3, 10, 28)
        )

        // Configured at 09:00 -> diff > 45 min -> suggests 10:30
        val farSettings = ReminderSettings(reminderHour = 9, reminderMinute = 0)
        val farMetrics = MetricsCalculator.calculate(records, farSettings, today, zoneId = zone)
        assertNotNull(farMetrics.averageIntakeTime)
        assertEquals(LocalTime.of(10, 30), farMetrics.suggestedReminderTime)

        // Configured at 10:15 -> diff < 45 min -> null suggestion
        val closeSettings = ReminderSettings(reminderHour = 10, reminderMinute = 15)
        val closeMetrics = MetricsCalculator.calculate(records, closeSettings, today, zoneId = zone)
        assertNull(closeMetrics.suggestedReminderTime)
    }

    @Test
    fun `weekly adherence returns 8 points and achievements unlock properly`() {
        val today = LocalDate.of(2026, 12, 29)
        val records = (0L until 10L).map { offset ->
            record(today.minusDays(offset), grams = 55.0, id = "d-$offset")
        }
        val history = listOf(
            ContainerHistoryEntry("h1", today.minusDays(60), today.minusDays(5), 300.0, 55)
        )
        val metrics = MetricsCalculator.calculate(
            records = records,
            settings = ReminderSettings(),
            today = today,
            containerHistory = history
        )
        assertEquals(8, metrics.weeklyAdherence.size)
        assertEquals("Actual", metrics.weeklyAdherence.last().weekLabel)

        val byId = metrics.achievements.associateBy { it.id }
        assertTrue(byId.getValue(AchievementId.FIRST_DOSE).unlocked)
        assertTrue(byId.getValue(AchievementId.WEEK_PERFECT).unlocked)
        assertTrue(byId.getValue(AchievementId.HALF_KILO).unlocked)
        assertTrue(byId.getValue(AchievementId.FIRST_TUB).unlocked)
        assertFalse(byId.getValue(AchievementId.MONTH_TITAN).unlocked)
        assertFalse(byId.getValue(AchievementId.CENTURION).unlocked)
    }

    @Test
    fun `empty records, future records, and estimatedDaysRemaining edge cases`() {
        val today = LocalDate.of(2026, 12, 29)
        val emptyMetrics = MetricsCalculator.calculate(emptyList(), ReminderSettings(), today, isEnglish = true)
        assertEquals(0, emptyMetrics.currentStreak)
        assertEquals(0f, emptyMetrics.adherence7Days, 0.01f)
        assertEquals("Now", emptyMetrics.weeklyAdherence.last().weekLabel)

        val overLogged = listOf(
            record(today, id = "1"),
            record(today, id = "2"),
            record(today.plusDays(2), id = "future")
        )
        val overMetrics = MetricsCalculator.calculate(overLogged, ReminderSettings(), today, isEnglish = false)
        assertEquals(100f, overMetrics.adherence7Days, 0.01f)
        assertEquals(1, overMetrics.totalCompletedDays)
        assertEquals("Actual", overMetrics.weeklyAdherence.last().weekLabel)

        assertEquals(0, MetricsCalculator.estimatedDaysRemaining(100.0, 0.0))
        assertEquals(0, MetricsCalculator.estimatedDaysRemaining(-15.0, 5.0))
        assertEquals(12, MetricsCalculator.estimatedDaysRemaining(64.0, 5.0))
    }

    @Test
    fun `loading phase metrics compute current day number and remaining days`() {
        val today = LocalDate.of(2026, 12, 29)
        val settings = ReminderSettings(
            dosePhase = DosePhase.LOADING,
            dosesPerDay = 4,
            loadingStartDateIso = "2026-12-27",
            loadingDurationDays = 5
        )
        val metrics = MetricsCalculator.calculate(emptyList(), settings, today)
        assertEquals(3, metrics.loadingDayNumber)
        assertEquals(3, metrics.loadingDaysRemaining)
    }

    @Test
    fun `dayStatus returns REST_DAY for dates strictly before earliestRecordDate`() {
        val today = LocalDate.of(2026, 12, 29)
        val settings = ReminderSettings()
        val earliest = today
        assertEquals(
            DayStatus.REST_DAY,
            MetricsCalculator.dayStatus(
                date = today.minusDays(3),
                today = today,
                recordsByDate = emptyMap(),
                settings = settings,
                earliestRecordDate = earliest
            )
        )
        assertEquals(
            DayStatus.MISSED,
            MetricsCalculator.dayStatus(
                date = today.minusDays(1),
                today = today,
                recordsByDate = emptyMap(),
                settings = settings,
                earliestRecordDate = today.minusDays(5)
            )
        )
    }
}
