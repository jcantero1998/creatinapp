package com.creatineapp.android.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.widget.CreatineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val triggerType = intent.getStringExtra(ReminderScheduler.EXTRA_TRIGGER_TYPE)
            ?: ReminderScheduler.TRIGGER_SCHEDULED
        val isTest = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_TEST, false)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as CreatineApplication
                val repository = app.repository
                val today = LocalDate.now()
                val now = LocalDateTime.now()

                repository.applyAutoLoadingTransitionIfNeeded(today)
                val settings = repository.getSettings()
                val takenToday = repository.getRecords().count { it.date == today }

                if (triggerType == ReminderScheduler.TRIGGER_SNOOZE && isTest) {
                    NotificationHelper.showReminderNotification(
                        context = context,
                        settings = settings,
                        takenToday = takenToday,
                        isSmartNag = false,
                        isTest = true
                    )
                    return@launch
                }

                val isPaused = ReminderTimeCalculator.isPausedOn(settings, today)

                if (!settings.enabled || isPaused || takenToday >= settings.effectiveDosesPerDay) {
                    ReminderScheduler.cancelFollowUpAlarms(context)
                    repository.setSnoozeUntilMillis(null)
                    if (settings.enabled) {
                        ReminderScheduler.scheduleNextMainReminder(
                            context = context,
                            settings = settings,
                            todayTakenDoses = takenToday,
                            now = now
                        )
                    } else {
                        ReminderScheduler.cancelAll(context)
                    }
                    CreatineWidgetProvider.requestUpdate(context)
                    return@launch
                }

                when (triggerType) {
                    ReminderScheduler.TRIGGER_SCHEDULED -> {
                        repository.resetNagCount(today)
                        repository.setSnoozeUntilMillis(null)
                        NotificationHelper.showReminderNotification(
                            context = context,
                            settings = settings,
                            takenToday = takenToday,
                            isSmartNag = false
                        )
                        ReminderScheduler.scheduleSmartNag(
                            context = context,
                            settings = settings,
                            todayTakenDoses = takenToday,
                            todayNagCount = 0,
                            now = now
                        )
                        ReminderScheduler.scheduleNextMainReminder(
                            context = context,
                            settings = settings,
                            todayTakenDoses = takenToday,
                            now = now
                        )
                    }

                    ReminderScheduler.TRIGGER_SMART_NAG -> {
                        val nagNumber = repository.incrementNagCount(today)
                        NotificationHelper.showReminderNotification(
                            context = context,
                            settings = settings,
                            takenToday = takenToday,
                            isSmartNag = true,
                            nagNumber = nagNumber
                        )
                        ReminderScheduler.scheduleSmartNag(
                            context = context,
                            settings = settings,
                            todayTakenDoses = takenToday,
                            todayNagCount = nagNumber,
                            now = now
                        )
                    }

                    ReminderScheduler.TRIGGER_SNOOZE -> {
                        repository.setSnoozeUntilMillis(null)
                        val currentNagCount = repository.getNagCountForDate(today)
                        NotificationHelper.showReminderNotification(
                            context = context,
                            settings = settings,
                            takenToday = takenToday,
                            isSmartNag = false
                        )
                        ReminderScheduler.scheduleSmartNag(
                            context = context,
                            settings = settings,
                            todayTakenDoses = takenToday,
                            todayNagCount = currentNagCount,
                            now = now
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
