package com.creatineapp.android.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.creatineapp.android.domain.BackupData
import com.creatineapp.android.domain.ContainerHistorySerializer
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.IntakeRecordSerializer
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.NotificationStyle
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

private val Context.creatineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "creatineapp_prefs"
)

data class LogDoseResult(
    val settings: ReminderSettings,
    val todayTakenDoses: Int,
    val didCrossLowStockThreshold: Boolean,
    val isDailyGoalCompleted: Boolean
)

class CreatineRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.creatineDataStore)

    private object Keys {
        val ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val ACTIVE_DAYS = stringSetPreferencesKey("active_days")
        val SMART_NAG_ENABLED = booleanPreferencesKey("smart_nag_enabled")
        val SMART_NAG_INTERVAL_MIN = intPreferencesKey("smart_nag_interval_min")
        val SMART_NAG_MAX_COUNT = intPreferencesKey("smart_nag_max_count")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        val NOTIFICATION_STYLE = stringPreferencesKey("notification_style")
        val REMINDER_TONE = stringPreferencesKey("reminder_tone")
        val CUSTOM_MESSAGE = stringPreferencesKey("custom_message")
        val CUSTOM_PHRASES = stringPreferencesKey("custom_phrases")
        val MUTED_BUILTIN_PHRASES = stringSetPreferencesKey("muted_builtin_phrases")
        val DOSE_PHASE = stringPreferencesKey("dose_phase")
        val GRAMS_PER_DOSE = doublePreferencesKey("grams_per_dose")
        val DOSES_PER_DAY = intPreferencesKey("doses_per_day")
        val LOADING_INTERVAL_HOURS = intPreferencesKey("loading_interval_hours")
        val LOADING_START_DATE_ISO = stringPreferencesKey("loading_start_date_iso")
        val LOADING_DURATION_DAYS = intPreferencesKey("loading_duration_days")
        val AUTO_SWITCH_MAINTENANCE = booleanPreferencesKey("auto_switch_maintenance")
        val PAUSE_UNTIL_DATE_ISO = stringPreferencesKey("pause_until_date_iso")
        val PAUSED_DATES_ISO = stringSetPreferencesKey("paused_dates_iso")
        val STOCK_ENABLED = booleanPreferencesKey("stock_enabled")
        val CONTAINER_TOTAL_GRAMS = doublePreferencesKey("container_total_grams")
        val STOCK_REMAINING_GRAMS = doublePreferencesKey("stock_remaining_grams")
        val LOW_STOCK_THRESHOLD_GRAMS = doublePreferencesKey("low_stock_threshold_grams")
        val CONTAINER_START_DATE_ISO = stringPreferencesKey("container_start_date_iso")
        val CONTAINER_HISTORY = stringPreferencesKey("container_history")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val CUSTOM_REMINDER_TIMES = stringPreferencesKey("custom_reminder_times")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val INTAKE_RECORDS = stringPreferencesKey("intake_records")
        val NAG_DATE_ISO = stringPreferencesKey("nag_date_iso")
        val NAG_COUNT_TODAY = intPreferencesKey("nag_count_today")
        val SNOOZE_UNTIL_MILLIS = longPreferencesKey("snooze_until_millis")
    }

    val settingsFlow: Flow<ReminderSettings> = dataStore.data.map { prefs ->
        readSettings(prefs)
    }

    val recordsFlow: Flow<List<IntakeRecord>> = dataStore.data.map { prefs ->
        IntakeRecordSerializer.deserialize(prefs[Keys.INTAKE_RECORDS].orEmpty())
            .sortedBy { it.timestampEpochMillis }
    }

    val containerHistoryFlow: Flow<List<ContainerHistoryEntry>> = dataStore.data.map { prefs ->
        ContainerHistorySerializer.deserialize(prefs[Keys.CONTAINER_HISTORY].orEmpty())
            .sortedByDescending { it.endDate }
    }

    val snoozeUntilFlow: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[Keys.SNOOZE_UNTIL_MILLIS]
    }

    suspend fun getSettings(): ReminderSettings {
        return readSettings(dataStore.data.first())
    }

    suspend fun getRecords(): List<IntakeRecord> {
        return recordsFlow.first()
    }

    suspend fun getContainerHistory(): List<ContainerHistoryEntry> {
        return containerHistoryFlow.first()
    }

    suspend fun updateSettings(transform: (ReminderSettings) -> ReminderSettings): ReminderSettings {
        var updated = ReminderSettings()
        dataStore.edit { prefs ->
            val current = readSettings(prefs)
            val next = transform(current)
            updated = next
            writeSettings(prefs, next)
        }
        return updated
    }

    suspend fun logDose(
        date: LocalDate = LocalDate.now(),
        customGrams: Double? = null,
        timestampMillis: Long = System.currentTimeMillis()
    ): LogDoseResult {
        var result = LogDoseResult(
            settings = ReminderSettings(),
            todayTakenDoses = 0,
            didCrossLowStockThreshold = false,
            isDailyGoalCompleted = false
        )

        dataStore.edit { prefs ->
            val currentSettings = readSettings(prefs)
            val records = IntakeRecordSerializer.deserialize(prefs[Keys.INTAKE_RECORDS].orEmpty())
                .toMutableList()
            val grams = (customGrams ?: currentSettings.gramsPerDose).coerceAtLeast(0.5)
            val targetDoses = currentSettings.effectiveDosesPerDay

            val newRecord = IntakeRecord(
                id = UUID.randomUUID().toString(),
                date = date,
                timestampEpochMillis = timestampMillis,
                grams = grams,
                targetDosesForDay = targetDoses
            )
            records.add(newRecord)
            prefs[Keys.INTAKE_RECORDS] = IntakeRecordSerializer.serialize(records)

            val previousRemaining = currentSettings.stockRemainingGrams
            val newRemaining = if (currentSettings.stockEnabled) {
                (previousRemaining - grams).coerceAtLeast(0.0)
            } else {
                previousRemaining
            }
            val updatedSettings = currentSettings.copy(stockRemainingGrams = newRemaining)
            writeSettings(prefs, updatedSettings)

            val crossedLowStock = currentSettings.stockEnabled &&
                previousRemaining > currentSettings.lowStockThresholdGrams &&
                newRemaining <= currentSettings.lowStockThresholdGrams

            val takenOnDate = records.count { it.date == date }
            result = LogDoseResult(
                settings = updatedSettings,
                todayTakenDoses = takenOnDate,
                didCrossLowStockThreshold = crossedLowStock,
                isDailyGoalCompleted = takenOnDate >= targetDoses
            )
        }

        return result
    }

    suspend fun undoLastDose(date: LocalDate = LocalDate.now()): Boolean {
        var removed = false
        dataStore.edit { prefs ->
            val currentSettings = readSettings(prefs)
            val records = IntakeRecordSerializer.deserialize(prefs[Keys.INTAKE_RECORDS].orEmpty())
                .toMutableList()

            val candidateIndex = records.indices
                .filter { records[it].date == date }
                .maxByOrNull { records[it].timestampEpochMillis }

            if (candidateIndex != null) {
                val deleted = records.removeAt(candidateIndex)
                prefs[Keys.INTAKE_RECORDS] = IntakeRecordSerializer.serialize(records)
                if (currentSettings.stockEnabled) {
                    val restored = (currentSettings.stockRemainingGrams + deleted.grams)
                        .coerceAtMost(currentSettings.containerTotalGrams.coerceAtLeast(deleted.grams))
                    writeSettings(prefs, currentSettings.copy(stockRemainingGrams = restored))
                }
                removed = true
            }
        }
        return removed
    }

    suspend fun refillStock(containerGrams: Double, today: LocalDate = LocalDate.now()) {
        val safeGrams = containerGrams.coerceIn(10.0, 20000.0)
        dataStore.edit { prefs ->
            val currentSettings = readSettings(prefs)
            val records = IntakeRecordSerializer.deserialize(prefs[Keys.INTAKE_RECORDS].orEmpty())
            val startDate = runCatching { LocalDate.parse(currentSettings.currentContainerStartDateIso) }
                .getOrNull() ?: today
            val daysLasted = ChronoUnit.DAYS.between(startDate, today).toInt().coerceAtLeast(1)

            val shouldArchive = currentSettings.stockEnabled &&
                (currentSettings.stockRemainingGrams < currentSettings.containerTotalGrams ||
                    (records.isNotEmpty() && startDate.isBefore(today)))

            if (shouldArchive) {
                val history = ContainerHistorySerializer.deserialize(prefs[Keys.CONTAINER_HISTORY].orEmpty())
                    .toMutableList()
                history.add(
                    ContainerHistoryEntry(
                        id = UUID.randomUUID().toString(),
                        startDate = startDate,
                        endDate = today,
                        totalGrams = currentSettings.containerTotalGrams,
                        daysLasted = daysLasted
                    )
                )
                prefs[Keys.CONTAINER_HISTORY] = ContainerHistorySerializer.serialize(history)
            }

            writeSettings(
                prefs,
                currentSettings.copy(
                    containerTotalGrams = safeGrams,
                    stockRemainingGrams = safeGrams,
                    currentContainerStartDateIso = today.toString()
                )
            )
        }
    }

    suspend fun setStockRemaining(remainingGrams: Double) {
        updateSettings {
            val clamped = remainingGrams.coerceIn(0.0, 20000.0)
            val newTotal = maxOf(it.containerTotalGrams, clamped)
            it.copy(
                containerTotalGrams = newTotal,
                stockRemainingGrams = clamped
            )
        }
    }

    suspend fun pauseForDays(days: Int, fromDate: LocalDate = LocalDate.now()): ReminderSettings {
        val safeDays = days.coerceIn(1, 90)
        val until = fromDate.plusDays((safeDays - 1).toLong())
        val newDates = (0L until safeDays.toLong()).map { fromDate.plusDays(it).toString() }.toSet()
        return updateSettings { current ->
            current.copy(
                pauseUntilDateIso = until.toString(),
                pausedDatesIso = current.pausedDatesIso + newDates
            )
        }
    }

    suspend fun resumeFromPause(today: LocalDate = LocalDate.now()): ReminderSettings {
        return updateSettings { current ->
            val keptPastDates = current.pausedDatesIso.filter { iso ->
                val d = runCatching { LocalDate.parse(iso) }.getOrNull()
                d != null && d.isBefore(today)
            }.toSet()
            current.copy(
                pauseUntilDateIso = null,
                pausedDatesIso = keptPastDates
            )
        }
    }

    suspend fun applyAutoLoadingTransitionIfNeeded(today: LocalDate = LocalDate.now()): Boolean {
        var transitioned = false
        dataStore.edit { prefs ->
            val current = readSettings(prefs)
            val next = ReminderTimeCalculator.applyLoadingTransitionIfNeeded(current, today)
            if (next != current) {
                writeSettings(prefs, next)
                transitioned = true
            }
        }
        return transitioned
    }

    suspend fun exportBackup(): BackupData {
        val prefs = dataStore.data.first()
        return BackupData(
            settings = readSettings(prefs),
            records = IntakeRecordSerializer.deserialize(prefs[Keys.INTAKE_RECORDS].orEmpty())
                .sortedBy { it.timestampEpochMillis },
            containerHistory = ContainerHistorySerializer.deserialize(prefs[Keys.CONTAINER_HISTORY].orEmpty())
                .sortedBy { it.endDate }
        )
    }

    suspend fun importBackup(data: BackupData) {
        dataStore.edit { prefs ->
            writeSettings(prefs, data.settings.copy(onboardingCompleted = true))
            prefs[Keys.INTAKE_RECORDS] = IntakeRecordSerializer.serialize(data.records)
            prefs[Keys.CONTAINER_HISTORY] = ContainerHistorySerializer.serialize(data.containerHistory)
        }
    }

    suspend fun getNagCountForDate(date: LocalDate): Int {
        val prefs = dataStore.data.first()
        val savedDate = prefs[Keys.NAG_DATE_ISO]
        return if (savedDate == date.toString()) {
            prefs[Keys.NAG_COUNT_TODAY] ?: 0
        } else {
            0
        }
    }

    suspend fun incrementNagCount(date: LocalDate): Int {
        var newCount = 0
        dataStore.edit { prefs ->
            val dateStr = date.toString()
            val current = if (prefs[Keys.NAG_DATE_ISO] == dateStr) {
                prefs[Keys.NAG_COUNT_TODAY] ?: 0
            } else {
                0
            }
            newCount = current + 1
            prefs[Keys.NAG_DATE_ISO] = dateStr
            prefs[Keys.NAG_COUNT_TODAY] = newCount
        }
        return newCount
    }

    suspend fun resetNagCount(date: LocalDate) {
        dataStore.edit { prefs ->
            prefs[Keys.NAG_DATE_ISO] = date.toString()
            prefs[Keys.NAG_COUNT_TODAY] = 0
        }
    }

    suspend fun getSnoozeUntilMillis(): Long? {
        return dataStore.data.first()[Keys.SNOOZE_UNTIL_MILLIS]
    }

    suspend fun setSnoozeUntilMillis(epochMillis: Long?) {
        dataStore.edit { prefs ->
            if (epochMillis != null) {
                prefs[Keys.SNOOZE_UNTIL_MILLIS] = epochMillis
            } else {
                prefs.remove(Keys.SNOOZE_UNTIL_MILLIS)
            }
        }
    }

    private fun readSettings(prefs: Preferences): ReminderSettings {
        val defaults = ReminderSettings()
        val activeDays = prefs[Keys.ACTIVE_DAYS]
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?: defaults.activeDays

        val style = prefs[Keys.NOTIFICATION_STYLE]
            ?.let { name -> NotificationStyle.entries.firstOrNull { it.name == name } }
            ?: defaults.notificationStyle

        val tone = prefs[Keys.REMINDER_TONE]
            ?.let { name -> ReminderTone.entries.firstOrNull { it.name == name } }
            ?: defaults.reminderTone

        val phase = prefs[Keys.DOSE_PHASE]
            ?.let { name -> DosePhase.entries.firstOrNull { it.name == name } }
            ?: defaults.dosePhase

        val appLanguage = prefs[Keys.APP_LANGUAGE]
            ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
            ?: defaults.appLanguage

        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
            ?: defaults.themeMode

        val customReminderTimes = prefs[Keys.CUSTOM_REMINDER_TIMES]
            ?.lines()
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.let { list ->
                ReminderTimeCalculator.parseCustomTimes(list)
                    .take(8)
                    .map { DateFormatting.formatHourMinute(it.hour, it.minute) }
            }
            ?: defaults.customReminderTimes

        val customPhrases = prefs[Keys.CUSTOM_PHRASES]
            ?.lines()
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: defaults.customPhrases

        val pausedDates = prefs[Keys.PAUSED_DATES_ISO] ?: defaults.pausedDatesIso
        val loadingStart = prefs[Keys.LOADING_START_DATE_ISO]?.takeIf { it.isNotBlank() }
        val pauseUntil = prefs[Keys.PAUSE_UNTIL_DATE_ISO]?.takeIf { it.isNotBlank() }
        val containerStart = prefs[Keys.CONTAINER_START_DATE_ISO]?.takeIf { it.isNotBlank() }
            ?: defaults.currentContainerStartDateIso

        return ReminderSettings(
            enabled = prefs[Keys.ENABLED] ?: defaults.enabled,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: defaults.reminderHour).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: defaults.reminderMinute).coerceIn(0, 59),
            activeDays = activeDays,
            smartNagEnabled = prefs[Keys.SMART_NAG_ENABLED] ?: defaults.smartNagEnabled,
            smartNagIntervalMinutes = (prefs[Keys.SMART_NAG_INTERVAL_MIN] ?: defaults.smartNagIntervalMinutes).coerceIn(5, 240),
            smartNagMaxCount = (prefs[Keys.SMART_NAG_MAX_COUNT] ?: defaults.smartNagMaxCount).coerceIn(1, 24),
            snoozeMinutes = (prefs[Keys.SNOOZE_MINUTES] ?: defaults.snoozeMinutes).coerceIn(1, 180),
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: defaults.quietHoursEnabled,
            quietStartHour = (prefs[Keys.QUIET_START_HOUR] ?: defaults.quietStartHour).coerceIn(0, 23),
            quietStartMinute = (prefs[Keys.QUIET_START_MINUTE] ?: defaults.quietStartMinute).coerceIn(0, 59),
            notificationStyle = style,
            reminderTone = tone,
            customMessage = prefs[Keys.CUSTOM_MESSAGE] ?: defaults.customMessage,
            customPhrases = customPhrases,
            mutedBuiltinPhrases = prefs[Keys.MUTED_BUILTIN_PHRASES] ?: defaults.mutedBuiltinPhrases,
            dosePhase = phase,
            gramsPerDose = (prefs[Keys.GRAMS_PER_DOSE] ?: defaults.gramsPerDose).coerceIn(0.5, 50.0),
            dosesPerDay = (prefs[Keys.DOSES_PER_DAY] ?: defaults.dosesPerDay).coerceIn(1, 8),
            loadingIntervalHours = (prefs[Keys.LOADING_INTERVAL_HOURS] ?: defaults.loadingIntervalHours).coerceIn(1, 12),
            loadingStartDateIso = loadingStart,
            loadingDurationDays = (prefs[Keys.LOADING_DURATION_DAYS] ?: defaults.loadingDurationDays).coerceIn(2, 30),
            autoSwitchToMaintenance = prefs[Keys.AUTO_SWITCH_MAINTENANCE] ?: defaults.autoSwitchToMaintenance,
            pauseUntilDateIso = pauseUntil,
            pausedDatesIso = pausedDates,
            stockEnabled = prefs[Keys.STOCK_ENABLED] ?: defaults.stockEnabled,
            containerTotalGrams = (prefs[Keys.CONTAINER_TOTAL_GRAMS] ?: defaults.containerTotalGrams).coerceIn(10.0, 20000.0),
            stockRemainingGrams = (prefs[Keys.STOCK_REMAINING_GRAMS] ?: defaults.stockRemainingGrams).coerceIn(0.0, 20000.0),
            lowStockThresholdGrams = (prefs[Keys.LOW_STOCK_THRESHOLD_GRAMS] ?: defaults.lowStockThresholdGrams).coerceIn(1.0, 5000.0),
            currentContainerStartDateIso = containerStart,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: defaults.onboardingCompleted,
            appLanguage = appLanguage,
            customReminderTimes = customReminderTimes,
            themeMode = themeMode
        )
    }

    private fun writeSettings(prefs: MutablePreferences, settings: ReminderSettings) {
        prefs[Keys.ENABLED] = settings.enabled
        prefs[Keys.REMINDER_HOUR] = settings.reminderHour
        prefs[Keys.REMINDER_MINUTE] = settings.reminderMinute
        prefs[Keys.ACTIVE_DAYS] = settings.activeDays.map { it.toString() }.toSet()
        prefs[Keys.SMART_NAG_ENABLED] = settings.smartNagEnabled
        prefs[Keys.SMART_NAG_INTERVAL_MIN] = settings.smartNagIntervalMinutes
        prefs[Keys.SMART_NAG_MAX_COUNT] = settings.smartNagMaxCount
        prefs[Keys.SNOOZE_MINUTES] = settings.snoozeMinutes
        prefs[Keys.QUIET_HOURS_ENABLED] = settings.quietHoursEnabled
        prefs[Keys.QUIET_START_HOUR] = settings.quietStartHour
        prefs[Keys.QUIET_START_MINUTE] = settings.quietStartMinute
        prefs[Keys.NOTIFICATION_STYLE] = settings.notificationStyle.name
        prefs[Keys.REMINDER_TONE] = settings.reminderTone.name
        prefs[Keys.CUSTOM_MESSAGE] = settings.customMessage
        prefs[Keys.CUSTOM_PHRASES] = settings.customPhrases.joinToString("\n")
        prefs[Keys.MUTED_BUILTIN_PHRASES] = settings.mutedBuiltinPhrases
        prefs[Keys.DOSE_PHASE] = settings.dosePhase.name
        prefs[Keys.GRAMS_PER_DOSE] = settings.gramsPerDose
        prefs[Keys.DOSES_PER_DAY] = settings.dosesPerDay
        prefs[Keys.LOADING_INTERVAL_HOURS] = settings.loadingIntervalHours
        if (settings.loadingStartDateIso != null) {
            prefs[Keys.LOADING_START_DATE_ISO] = settings.loadingStartDateIso
        } else {
            prefs.remove(Keys.LOADING_START_DATE_ISO)
        }
        prefs[Keys.LOADING_DURATION_DAYS] = settings.loadingDurationDays
        prefs[Keys.AUTO_SWITCH_MAINTENANCE] = settings.autoSwitchToMaintenance
        if (settings.pauseUntilDateIso != null) {
            prefs[Keys.PAUSE_UNTIL_DATE_ISO] = settings.pauseUntilDateIso
        } else {
            prefs.remove(Keys.PAUSE_UNTIL_DATE_ISO)
        }
        prefs[Keys.PAUSED_DATES_ISO] = settings.pausedDatesIso
        prefs[Keys.STOCK_ENABLED] = settings.stockEnabled
        prefs[Keys.CONTAINER_TOTAL_GRAMS] = settings.containerTotalGrams
        prefs[Keys.STOCK_REMAINING_GRAMS] = settings.stockRemainingGrams
        prefs[Keys.LOW_STOCK_THRESHOLD_GRAMS] = settings.lowStockThresholdGrams
        prefs[Keys.CONTAINER_START_DATE_ISO] = settings.currentContainerStartDateIso
        prefs[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
        prefs[Keys.APP_LANGUAGE] = settings.appLanguage.name
        prefs[Keys.CUSTOM_REMINDER_TIMES] = settings.customReminderTimes.joinToString("\n")
        prefs[Keys.THEME_MODE] = settings.themeMode.name
    }
}
