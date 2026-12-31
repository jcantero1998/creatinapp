package com.creatineapp.android.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.R
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.ui.withAppLanguage
import com.creatineapp.android.widget.CreatineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val now = LocalDateTime.now()

        if (action == NotificationHelper.ACTION_SNOOZE) {
            // Schedule snooze synchronously BEFORE any DataStore IO so closing the app
            // immediately after tapping Snooze cannot drop the alarm.
            val snoozeMinutes = intent
                .getIntExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, 15)
                .coerceIn(1, 180)
            val isTest = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST, false)
            val appLanguage = intent.getStringExtra(NotificationHelper.EXTRA_APP_LANGUAGE)
                ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
                ?: AppLanguage.SYSTEM

            NotificationHelper.cancelReminderNotification(context)
            val snoozeUntilMillis = ReminderScheduler.scheduleSnooze(
                context = context,
                snoozeMinutes = snoozeMinutes,
                now = now,
                isTest = isTest
            )
            val targetTime = ReminderTimeCalculator.computeSnoozeTime(now, snoozeMinutes)
            val timeLabel = DateFormatting.formatHourMinute(targetTime.hour, targetTime.minute)
            val loc = context.withAppLanguage(appLanguage)
            Toast.makeText(
                context.applicationContext,
                loc.getString(R.string.toast_snoozed, snoozeMinutes, timeLabel),
                Toast.LENGTH_SHORT
            ).show()

            if (!isTest) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as CreatineApplication
                        app.repository.setSnoozeUntilMillis(snoozeUntilMillis)
                        CreatineWidgetProvider.requestUpdate(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            return
        }

        if (action == NotificationHelper.ACTION_MARK_TAKEN) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as CreatineApplication
                    val repository = app.repository
                    val today = LocalDate.now()

                    repository.applyAutoLoadingTransitionIfNeeded(today)

                    val result = repository.logDose(date = today)
                    if (result.isDailyGoalCompleted) {
                        NotificationHelper.cancelReminderNotification(context)
                        ReminderScheduler.cancelFollowUpAlarms(context)
                        repository.resetNagCount(today)
                        repository.setSnoozeUntilMillis(null)
                    } else {
                        NotificationHelper.cancelReminderNotification(context)
                    }

                    if (result.settings.enabled) {
                        ReminderScheduler.scheduleNextMainReminder(
                            context = context,
                            settings = result.settings,
                            todayTakenDoses = result.todayTakenDoses,
                            now = now
                        )
                    }

                    if (result.didCrossLowStockThreshold) {
                        val daysLeft = MetricsCalculator.estimatedDaysRemaining(
                            stockRemainingGrams = result.settings.stockRemainingGrams,
                            dailyGramsTarget = result.settings.dailyGramsTarget
                        )
                        NotificationHelper.showLowStockNotification(
                            context = context,
                            remainingGrams = result.settings.stockRemainingGrams,
                            estimatedDays = daysLeft,
                            language = result.settings.appLanguage
                        )
                    }

                    CreatineWidgetProvider.requestUpdate(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
