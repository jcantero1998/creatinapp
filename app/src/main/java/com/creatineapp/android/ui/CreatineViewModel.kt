package com.creatineapp.android.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.R
import com.creatineapp.android.domain.BackupSerializer
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.CreatineMetrics
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.notifications.NotificationHelper
import com.creatineapp.android.notifications.ReminderScheduler
import com.creatineapp.android.widget.CreatineWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

data class CreatineUiState(
    val isLoaded: Boolean = false,
    val settings: ReminderSettings = ReminderSettings(),
    val records: List<IntakeRecord> = emptyList(),
    val containerHistory: List<ContainerHistoryEntry> = emptyList(),
    val metrics: CreatineMetrics = MetricsCalculator.calculate(emptyList(), ReminderSettings()),
    val nextReminder: LocalDateTime? = null,
    val snoozedUntil: LocalDateTime? = null,
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val snackbarMessage: String? = null,
    val showCelebration: Boolean = false
)

private data class LocalUiOverlay(
    val selectedMonth: YearMonth,
    val selectedDate: LocalDate,
    val snackbarMessage: String?,
    val showCelebration: Boolean
)

class CreatineViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CreatineApplication
    private val repository = app.repository

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val showCelebration = MutableStateFlow(false)

    private val overlayFlow = combine(
        selectedMonth,
        selectedDate,
        snackbarMessage,
        showCelebration
    ) { month, date, message, celebration ->
        LocalUiOverlay(month, date, message, celebration)
    }

    val uiState: StateFlow<CreatineUiState> = combine(
        repository.settingsFlow,
        repository.recordsFlow,
        repository.containerHistoryFlow,
        repository.snoozeUntilFlow,
        overlayFlow
    ) { settings, records, containerHistory, snoozeMillis, overlay ->
        val today = LocalDate.now()
        val now = LocalDateTime.now()
        val nowMillis = System.currentTimeMillis()
        val isEn = app.isEnglishFor(settings.appLanguage)
        val metrics = MetricsCalculator.calculate(
            records = records,
            settings = settings,
            today = today,
            containerHistory = containerHistory,
            isEnglish = isEn
        )
        val nextReminder = ReminderTimeCalculator.nextScheduledReminder(
            settings = settings,
            now = now,
            todayTakenDoses = metrics.todayTakenDoses
        )
        val snoozedUntil = if (
            snoozeMillis != null &&
            snoozeMillis > nowMillis &&
            settings.enabled &&
            !metrics.isPausedToday &&
            metrics.todayTakenDoses < metrics.todayTargetDoses
        ) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(snoozeMillis), ZoneId.systemDefault())
        } else {
            null
        }
        CreatineUiState(
            isLoaded = true,
            settings = settings,
            records = records,
            containerHistory = containerHistory,
            metrics = metrics,
            nextReminder = nextReminder,
            snoozedUntil = snoozedUntil,
            selectedMonth = overlay.selectedMonth,
            selectedDate = overlay.selectedDate,
            snackbarMessage = overlay.snackbarMessage,
            showCelebration = overlay.showCelebration
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CreatineUiState()
    )

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            val transitioned = repository.applyAutoLoadingTransitionIfNeeded(today)
            val settings = repository.getSettings()
            rescheduleAlarmsInternal(today, settings)
            if (transitioned) {
                snackbarMessage.value = localizedString(settings.appLanguage, R.string.snack_auto_maintenance)
            }
            CreatineWidgetProvider.requestUpdate(app)
        }
    }

    fun rescheduleAlarms() {
        viewModelScope.launch {
            val today = LocalDate.now()
            repository.applyAutoLoadingTransitionIfNeeded(today)
            val settings = repository.getSettings()
            rescheduleAlarmsInternal(today, settings)
        }
    }

    private suspend fun rescheduleAlarmsInternal(today: LocalDate, settings: ReminderSettings) {
        val takenToday = repository.getRecords().count { it.date == today }
        if (!settings.enabled) {
            ReminderScheduler.cancelAll(app)
            repository.setSnoozeUntilMillis(null)
            return
        }
        ReminderScheduler.scheduleNextMainReminder(
            context = app,
            settings = settings,
            todayTakenDoses = takenToday
        )
        val snoozeUntil = repository.getSnoozeUntilMillis()
        val nowMillis = System.currentTimeMillis()
        if (snoozeUntil != null &&
            snoozeUntil > nowMillis &&
            !ReminderTimeCalculator.isPausedOn(settings, today) &&
            takenToday < settings.effectiveDosesPerDay
        ) {
            ReminderScheduler.scheduleSnoozeAt(app, snoozeUntil, isTest = false)
        } else if (snoozeUntil != null) {
            repository.setSnoozeUntilMillis(null)
        }
    }

    private fun localizedString(
        language: AppLanguage,
        @StringRes resId: Int,
        vararg args: Any
    ): String {
        val ctx = app.withAppLanguage(language)
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    fun logDose(date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val previousTodayCount = if (date == today) {
                repository.getRecords().count { it.date == today }
            } else {
                0
            }
            val currentSettings = repository.getSettings()
            val timestamp = if (date == today) {
                System.currentTimeMillis()
            } else {
                date.atTime(LocalTime.of(currentSettings.reminderHour, currentSettings.reminderMinute))
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }

            val result = repository.logDose(date = date, timestampMillis = timestamp)
            if (date == today) {
                val target = result.settings.effectiveDosesPerDay
                if (result.isDailyGoalCompleted) {
                    NotificationHelper.cancelReminderNotification(app)
                    ReminderScheduler.cancelFollowUpAlarms(app)
                    repository.resetNagCount(today)
                    repository.setSnoozeUntilMillis(null)
                    if (previousTodayCount < target) {
                        showCelebration.value = true
                    }
                }
                if (result.settings.enabled) {
                    ReminderScheduler.scheduleNextMainReminder(
                        context = app,
                        settings = result.settings,
                        todayTakenDoses = result.todayTakenDoses
                    )
                }
            }

            if (result.didCrossLowStockThreshold) {
                val daysLeft = MetricsCalculator.estimatedDaysRemaining(
                    stockRemainingGrams = result.settings.stockRemainingGrams,
                    dailyGramsTarget = result.settings.dailyGramsTarget
                )
                NotificationHelper.showLowStockNotification(
                    context = app,
                    remainingGrams = result.settings.stockRemainingGrams,
                    estimatedDays = daysLeft,
                    language = result.settings.appLanguage
                )
            }

            CreatineWidgetProvider.requestUpdate(app)

            val lang = result.settings.appLanguage
            snackbarMessage.value = if (date == today) {
                if (result.isDailyGoalCompleted) {
                    localizedString(lang, R.string.snack_dose_logged_done)
                } else {
                    localizedString(
                        lang,
                        R.string.snack_dose_logged_partial,
                        result.todayTakenDoses,
                        result.settings.effectiveDosesPerDay
                    )
                }
            } else {
                localizedString(lang, R.string.snack_dose_added_date, date.dayOfMonth, date.monthValue)
            }
        }
    }

    fun undoDose(date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            val removed = repository.undoLastDose(date)
            if (removed) {
                val settings = repository.getSettings()
                if (date == LocalDate.now()) {
                    val takenToday = repository.getRecords().count { it.date == date }
                    if (settings.enabled) {
                        ReminderScheduler.scheduleNextMainReminder(
                            context = app,
                            settings = settings,
                            todayTakenDoses = takenToday
                        )
                    }
                }
                CreatineWidgetProvider.requestUpdate(app)
                snackbarMessage.value = localizedString(settings.appLanguage, R.string.snack_dose_undone)
            }
        }
    }

    fun updateSettings(transform: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch {
            val updated = repository.updateSettings(transform)
            val today = LocalDate.now()
            val takenToday = repository.getRecords().count { it.date == today }
            if (updated.enabled) {
                ReminderScheduler.scheduleNextMainReminder(
                    context = app,
                    settings = updated,
                    todayTakenDoses = takenToday
                )
            } else {
                ReminderScheduler.cancelAll(app)
                NotificationHelper.cancelReminderNotification(app)
                repository.setSnoozeUntilMillis(null)
            }
            NotificationHelper.ensureChannels(app, updated.appLanguage)
            CreatineWidgetProvider.requestUpdate(app)
        }
    }

    fun pauseReminders(days: Int) {
        viewModelScope.launch {
            val updated = repository.pauseForDays(days)
            ReminderScheduler.cancelFollowUpAlarms(app)
            NotificationHelper.cancelReminderNotification(app)
            repository.setSnoozeUntilMillis(null)
            val takenToday = repository.getRecords().count { it.date == LocalDate.now() }
            if (updated.enabled) {
                ReminderScheduler.scheduleNextMainReminder(
                    context = app,
                    settings = updated,
                    todayTakenDoses = takenToday
                )
            }
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(updated.appLanguage, R.string.snack_paused_days, days)
        }
    }

    fun resumeReminders() {
        viewModelScope.launch {
            val updated = repository.resumeFromPause()
            val takenToday = repository.getRecords().count { it.date == LocalDate.now() }
            if (updated.enabled) {
                ReminderScheduler.scheduleNextMainReminder(
                    context = app,
                    settings = updated,
                    todayTakenDoses = takenToday
                )
            }
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(updated.appLanguage, R.string.snack_resumed)
        }
    }

    fun applySuggestedReminderTime(time: LocalTime) {
        viewModelScope.launch {
            val updated = repository.updateSettings { current ->
                if (current.customReminderTimes.isNotEmpty()) {
                    val parsed = ReminderTimeCalculator.parseCustomTimes(current.customReminderTimes)
                        .toMutableList()
                    if (parsed.isNotEmpty()) parsed[0] = time else parsed.add(time)
                    val sorted = parsed.distinct().sorted()
                    val first = sorted.first()
                    current.copy(
                        reminderHour = first.hour,
                        reminderMinute = first.minute,
                        customReminderTimes = sorted.take(8).map { DateFormatting.formatHourMinute(it.hour, it.minute) }
                    )
                } else {
                    current.copy(reminderHour = time.hour, reminderMinute = time.minute)
                }
            }
            val takenToday = repository.getRecords().count { it.date == LocalDate.now() }
            if (updated.enabled) {
                ReminderScheduler.scheduleNextMainReminder(app, updated, takenToday)
            }
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(
                updated.appLanguage,
                R.string.snack_time_adjusted,
                DateFormatting.formatHourMinute(time.hour, time.minute)
            )
        }
    }

    fun addReminderTime(hour: Int, minute: Int) {
        updateSettings { current ->
            val baseTimes = if (current.customReminderTimes.isNotEmpty()) {
                ReminderTimeCalculator.parseCustomTimes(current.customReminderTimes)
            } else {
                listOf(LocalTime.of(current.reminderHour, current.reminderMinute))
            }
            val merged = (baseTimes + LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
                .distinct()
                .sorted()
                .take(8)
            val first = merged.first()
            current.copy(
                reminderHour = first.hour,
                reminderMinute = first.minute,
                customReminderTimes = if (merged.size > 1) {
                    merged.map { DateFormatting.formatHourMinute(it.hour, it.minute) }
                } else {
                    emptyList()
                }
            )
        }
    }

    fun updateReminderTime(index: Int, hour: Int, minute: Int) {
        updateSettings { current ->
            val newTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            if (current.customReminderTimes.isEmpty()) {
                current.copy(reminderHour = newTime.hour, reminderMinute = newTime.minute)
            } else {
                val list = ReminderTimeCalculator.parseCustomTimes(current.customReminderTimes).toMutableList()
                if (index in list.indices) {
                    list[index] = newTime
                }
                val sorted = list.distinct().sorted().take(8)
                val first = sorted.firstOrNull() ?: newTime
                current.copy(
                    reminderHour = first.hour,
                    reminderMinute = first.minute,
                    customReminderTimes = if (sorted.size > 1) {
                        sorted.map { DateFormatting.formatHourMinute(it.hour, it.minute) }
                    } else {
                        emptyList()
                    }
                )
            }
        }
    }

    fun removeReminderTime(index: Int) {
        updateSettings { current ->
            val list = ReminderTimeCalculator.parseCustomTimes(current.customReminderTimes).toMutableList()
            if (index in list.indices) {
                list.removeAt(index)
            }
            val sorted = list.sorted()
            val first = sorted.firstOrNull()
                ?: LocalTime.of(current.reminderHour, current.reminderMinute)
            current.copy(
                reminderHour = first.hour,
                reminderMinute = first.minute,
                customReminderTimes = if (sorted.size > 1) {
                    sorted.map { DateFormatting.formatHourMinute(it.hour, it.minute) }
                } else {
                    emptyList()
                }
            )
        }
    }

    fun addCustomPhrase(phrase: String) {
        val cleaned = phrase.trim().take(120)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val updated = repository.updateSettings { current ->
                if (cleaned in current.customPhrases) {
                    current
                } else {
                    current.copy(customPhrases = current.customPhrases + cleaned)
                }
            }
            snackbarMessage.value = localizedString(updated.appLanguage, R.string.snack_phrase_added)
        }
    }

    fun removeCustomPhrase(phrase: String) {
        updateSettings { current ->
            current.copy(customPhrases = current.customPhrases.filterNot { it == phrase })
        }
    }

    fun muteBuiltinPhrase(phrase: String) {
        viewModelScope.launch {
            val updated = repository.updateSettings { current ->
                current.copy(mutedBuiltinPhrases = current.mutedBuiltinPhrases + phrase)
            }
            snackbarMessage.value = localizedString(updated.appLanguage, R.string.snack_phrase_muted)
        }
    }

    fun restoreMutedPhrases() {
        viewModelScope.launch {
            val updated = repository.updateSettings { current ->
                current.copy(mutedBuiltinPhrases = emptySet())
            }
            snackbarMessage.value = localizedString(updated.appLanguage, R.string.snack_phrases_restored)
        }
    }

    fun refillStock(containerGrams: Double) {
        viewModelScope.launch {
            repository.refillStock(containerGrams)
            val settings = repository.getSettings()
            val isEn = app.isEnglishFor(settings.appLanguage)
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(
                settings.appLanguage,
                R.string.snack_tub_refilled,
                formatGrams(containerGrams, isEn)
            )
        }
    }

    fun setStockRemaining(remainingGrams: Double) {
        viewModelScope.launch {
            repository.setStockRemaining(remainingGrams)
            val settings = repository.getSettings()
            val isEn = app.isEnglishFor(settings.appLanguage)
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(
                settings.appLanguage,
                R.string.snack_stock_updated,
                formatGrams(remainingGrams, isEn)
            )
        }
    }

    fun completeOnboarding(
        phase: DosePhase,
        gramsPerDose: Double,
        loadingDays: Int,
        containerGrams: Double,
        hour: Int,
        minute: Int,
        smartNag: Boolean,
        quietHour: Int,
        tone: ReminderTone
    ) {
        val today = LocalDate.now()
        updateSettings { current ->
            current.copy(
                enabled = true,
                dosePhase = phase,
                gramsPerDose = gramsPerDose,
                dosesPerDay = if (phase == DosePhase.LOADING) 4 else 1,
                loadingStartDateIso = if (phase == DosePhase.LOADING) today.toString() else null,
                loadingDurationDays = loadingDays,
                autoSwitchToMaintenance = true,
                containerTotalGrams = containerGrams,
                stockRemainingGrams = containerGrams,
                currentContainerStartDateIso = today.toString(),
                reminderHour = hour,
                reminderMinute = minute,
                smartNagEnabled = smartNag,
                quietHoursEnabled = true,
                quietStartHour = quietHour,
                quietStartMinute = 0,
                reminderTone = tone,
                onboardingCompleted = true
            )
        }
    }

    fun restartOnboarding() {
        updateSettings { it.copy(onboardingCompleted = false) }
    }

    suspend fun buildBackupJson(): String {
        return BackupSerializer.exportJson(repository.exportBackup())
    }

    suspend fun buildHistoryCsv(): String {
        return BackupSerializer.exportCsv(repository.getRecords())
    }

    fun importBackupJson(raw: String) {
        viewModelScope.launch {
            val currentLang = repository.getSettings().appLanguage
            val parsed = BackupSerializer.importJson(raw)
            if (parsed == null) {
                snackbarMessage.value = localizedString(currentLang, R.string.snack_backup_invalid)
                return@launch
            }
            repository.importBackup(parsed)
            val today = LocalDate.now()
            val takenToday = parsed.records.count { it.date == today }
            if (parsed.settings.enabled) {
                ReminderScheduler.scheduleNextMainReminder(
                    context = app,
                    settings = parsed.settings,
                    todayTakenDoses = takenToday
                )
            } else {
                ReminderScheduler.cancelAll(app)
            }
            NotificationHelper.ensureChannels(app, parsed.settings.appLanguage)
            CreatineWidgetProvider.requestUpdate(app)
            snackbarMessage.value = localizedString(
                parsed.settings.appLanguage,
                R.string.snack_backup_restored,
                parsed.records.size
            )
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val settings = repository.getSettings()
            val takenToday = repository.getRecords().count { it.date == LocalDate.now() }
            val shown = NotificationHelper.showReminderNotification(
                context = app,
                settings = settings,
                takenToday = takenToday,
                isTest = true
            )
            snackbarMessage.value = localizedString(
                settings.appLanguage,
                if (shown) R.string.snack_test_sent else R.string.snack_test_permission
            )
        }
    }

    fun showStringMessage(@StringRes resId: Int, vararg args: Any) {
        viewModelScope.launch {
            val lang = repository.getSettings().appLanguage
            snackbarMessage.value = localizedString(lang, resId, *args)
        }
    }

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        selectedMonth.value = YearMonth.from(date)
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    fun dismissCelebration() {
        showCelebration.value = false
    }
}
