package com.creatineapp.android.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.DosePhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CreatineRepositoryTest {

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private fun createRepository(): CreatineRepository =
        CreatineRepository(InMemoryPreferencesDataStore())

    @Test
    fun `updateSettings persists language, quiet hours, custom phrases, and muted phrases`() = runTest {
        val repo = createRepository()
        repo.updateSettings {
            it.copy(
                appLanguage = AppLanguage.ENGLISH,
                quietHoursEnabled = true,
                quietStartHour = 21,
                quietStartMinute = 30,
                customPhrases = listOf("Scoop time!", "No excuses"),
                mutedBuiltinPhrases = setOf("Muted one")
            )
        }

        val loaded = repo.getSettings()
        assertEquals(AppLanguage.ENGLISH, loaded.appLanguage)
        assertEquals(21, loaded.quietStartHour)
        assertEquals(30, loaded.quietStartMinute)
        assertEquals(listOf("Scoop time!", "No excuses"), loaded.customPhrases)
        assertEquals(setOf("Muted one"), loaded.mutedBuiltinPhrases)
    }

    @Test
    fun `logDose decrements stock and fires low stock threshold only once`() = runTest {
        val repo = createRepository()
        repo.updateSettings {
            it.copy(
                stockEnabled = true,
                containerTotalGrams = 300.0,
                stockRemainingGrams = 53.0,
                lowStockThresholdGrams = 50.0,
                gramsPerDose = 5.0
            )
        }

        val today = LocalDate.of(2026, 12, 29)
        val first = repo.logDose(date = today)
        assertEquals(48.0, first.settings.stockRemainingGrams, 0.001)
        assertTrue(first.didCrossLowStockThreshold)
        assertTrue(first.isDailyGoalCompleted)

        val second = repo.logDose(date = today)
        assertEquals(43.0, second.settings.stockRemainingGrams, 0.001)
        assertFalse(second.didCrossLowStockThreshold)
    }

    @Test
    fun `undoLastDose removes latest dose for date and restores stock capped at total`() = runTest {
        val repo = createRepository()
        repo.updateSettings {
            it.copy(
                containerTotalGrams = 300.0,
                stockRemainingGrams = 300.0,
                gramsPerDose = 5.0
            )
        }
        val today = LocalDate.of(2026, 12, 29)
        repo.logDose(date = today, timestampMillis = 1_000L)
        repo.logDose(date = today, timestampMillis = 2_000L)
        assertEquals(290.0, repo.getSettings().stockRemainingGrams, 0.001)

        assertTrue(repo.undoLastDose(today))
        val remaining = repo.getRecords()
        assertEquals(1, remaining.size)
        assertEquals(1_000L, remaining.first().timestampEpochMillis)
        assertEquals(295.0, repo.getSettings().stockRemainingGrams, 0.001)

        assertFalse(repo.undoLastDose(today.minusDays(5)))
    }

    @Test
    fun `refillStock archives previous container and resets current stock`() = runTest {
        val repo = createRepository()
        val start = LocalDate.of(2026, 11, 1)
        val refillDay = LocalDate.of(2026, 12, 29)
        repo.updateSettings {
            it.copy(
                stockEnabled = true,
                containerTotalGrams = 300.0,
                stockRemainingGrams = 10.0,
                currentContainerStartDateIso = start.toString()
            )
        }

        repo.refillStock(500.0, today = refillDay)
        val settings = repo.getSettings()
        assertEquals(500.0, settings.containerTotalGrams, 0.001)
        assertEquals(500.0, settings.stockRemainingGrams, 0.001)
        assertEquals(refillDay.toString(), settings.currentContainerStartDateIso)

        val history = repo.getContainerHistory()
        assertEquals(1, history.size)
        assertEquals(300.0, history.first().totalGrams, 0.001)
        assertEquals(58, history.first().daysLasted)
    }

    @Test
    fun `pauseForDays and resumeFromPause preserve past paused dates`() = runTest {
        val repo = createRepository()
        val start = LocalDate.of(2026, 12, 27)
        val today = LocalDate.of(2026, 12, 29)

        repo.pauseForDays(days = 5, fromDate = start) // 27, 28, 29, 30, 31
        val paused = repo.getSettings()
        assertEquals(5, paused.pausedDatesIso.size)
        assertEquals("2026-12-31", paused.pauseUntilDateIso)

        val resumed = repo.resumeFromPause(today = today)
        assertNull(resumed.pauseUntilDateIso)
        assertEquals(setOf("2026-12-27", "2026-12-28"), resumed.pausedDatesIso)
    }

    @Test
    fun `applyAutoLoadingTransitionIfNeeded switches phase and persists`() = runTest {
        val repo = createRepository()
        repo.updateSettings {
            it.copy(
                dosePhase = DosePhase.LOADING,
                dosesPerDay = 4,
                loadingStartDateIso = "2026-12-20",
                loadingDurationDays = 5,
                autoSwitchToMaintenance = true
            )
        }

        assertFalse(repo.applyAutoLoadingTransitionIfNeeded(LocalDate.of(2026, 12, 24)))
        assertTrue(repo.applyAutoLoadingTransitionIfNeeded(LocalDate.of(2026, 12, 25)))
        val updated = repo.getSettings()
        assertEquals(DosePhase.MAINTENANCE, updated.dosePhase)
        assertEquals(1, updated.effectiveDosesPerDay)
        assertNull(updated.loadingStartDateIso)
    }

    @Test
    fun `nag count increments, resets, and rolls over on a new date`() = runTest {
        val repo = createRepository()
        val day1 = LocalDate.of(2026, 12, 28)
        val day2 = LocalDate.of(2026, 12, 29)

        assertEquals(0, repo.getNagCountForDate(day1))
        assertEquals(1, repo.incrementNagCount(day1))
        assertEquals(2, repo.incrementNagCount(day1))
        assertEquals(2, repo.getNagCountForDate(day1))

        assertEquals(0, repo.getNagCountForDate(day2))
        assertEquals(1, repo.incrementNagCount(day2))
        repo.resetNagCount(day2)
        assertEquals(0, repo.getNagCountForDate(day2))
    }

    @Test
    fun `exportBackup and importBackup round-trip full repository state`() = runTest {
        val source = createRepository()
        val target = createRepository()

        source.updateSettings {
            it.copy(
                appLanguage = AppLanguage.SPANISH,
                reminderHour = 11,
                reminderMinute = 45,
                customPhrases = listOf("¡Dale caña!")
            )
        }
        source.logDose(date = LocalDate.of(2026, 12, 28))
        source.refillStock(500.0, today = LocalDate.of(2026, 12, 29))

        val backup = source.exportBackup()
        target.importBackup(backup)

        assertEquals(AppLanguage.SPANISH, target.getSettings().appLanguage)
        assertEquals(11, target.getSettings().reminderHour)
        assertEquals(listOf("¡Dale caña!"), target.getSettings().customPhrases)
        assertTrue(target.getSettings().onboardingCompleted)
        assertEquals(1, target.getRecords().size)
        assertEquals(1, target.getContainerHistory().size)
    }

    @Test
    fun `custom values persist beyond old limits including theme and custom times`() = runTest {
        val repo = createRepository()
        repo.updateSettings {
            it.copy(
                gramsPerDose = 7.25,
                containerTotalGrams = 1500.0,
                stockRemainingGrams = 1492.75,
                lowStockThresholdGrams = 120.0,
                customReminderTimes = listOf("21:15", "07:45", "14:30"),
                themeMode = AppThemeMode.LIGHT,
                loadingDurationDays = 20,
                dosesPerDay = 6,
                smartNagIntervalMinutes = 120,
                smartNagMaxCount = 15,
                snoozeMinutes = 45
            )
        }
        repo.pauseForDays(days = 45, fromDate = LocalDate.of(2026, 12, 29))

        val loaded = repo.getSettings()
        assertEquals(7.25, loaded.gramsPerDose, 0.001)
        assertEquals(1500.0, loaded.containerTotalGrams, 0.001)
        assertEquals(120.0, loaded.lowStockThresholdGrams, 0.001)
        assertEquals(listOf("07:45", "14:30", "21:15"), loaded.customReminderTimes)
        assertEquals(AppThemeMode.LIGHT, loaded.themeMode)
        assertEquals(20, loaded.loadingDurationDays)
        assertEquals(6, loaded.dosesPerDay)
        assertEquals(120, loaded.smartNagIntervalMinutes)
        assertEquals(15, loaded.smartNagMaxCount)
        assertEquals(45, loaded.snoozeMinutes)
        assertEquals(45, loaded.pausedDatesIso.size)
    }

    @Test
    fun `snoozeUntilMillis persists and clears cleanly`() = runTest {
        val repo = createRepository()
        assertEquals(null, repo.getSnoozeUntilMillis())

        val targetMillis = 1_800_000_000_000L
        repo.setSnoozeUntilMillis(targetMillis)
        assertEquals(targetMillis, repo.getSnoozeUntilMillis())

        repo.setSnoozeUntilMillis(null)
        assertEquals(null, repo.getSnoozeUntilMillis())
    }
}
