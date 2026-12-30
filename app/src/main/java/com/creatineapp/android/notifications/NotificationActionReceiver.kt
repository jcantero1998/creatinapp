package com.creatineapp.android.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.widget.CreatineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val action = intent.action

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as CreatineApplication
                val repository = app.repository
                val today = LocalDate.now()
                val now = LocalDateTime.now()

                repository.applyAutoLoadingTransitionIfNeeded(today)

                when (action) {
                    NotificationHelper.ACTION_MARK_TAKEN -> {
                        val result = repository.logDose(date = today)
                        if (result.isDailyGoalCompleted) {
                            NotificationHelper.cancelReminderNotification(context)
                            ReminderScheduler.cancelFollowUpAlarms(context)
                            repository.resetNagCount(today)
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
                    }

                    NotificationHelper.ACTION_SNOOZE -> {
                        val settings = repository.getSettings()
                        NotificationHelper.cancelReminderNotification(context)
                        ReminderScheduler.scheduleSnooze(
                            context = context,
                            snoozeMinutes = settings.snoozeMinutes,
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
