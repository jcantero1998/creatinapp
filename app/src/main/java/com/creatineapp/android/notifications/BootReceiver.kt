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

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as CreatineApplication
                val repository = app.repository
                val today = LocalDate.now()
                val nowMillis = System.currentTimeMillis()
                repository.applyAutoLoadingTransitionIfNeeded(today)
                val settings = repository.getSettings()
                val takenToday = repository.getRecords().count { it.date == today }

                if (settings.enabled) {
                    ReminderScheduler.scheduleNextMainReminder(
                        context = context,
                        settings = settings,
                        todayTakenDoses = takenToday,
                        now = LocalDateTime.now()
                    )
                    val snoozeUntil = repository.getSnoozeUntilMillis()
                    if (snoozeUntil != null &&
                        snoozeUntil > nowMillis &&
                        !ReminderTimeCalculator.isPausedOn(settings, today) &&
                        takenToday < settings.effectiveDosesPerDay
                    ) {
                        ReminderScheduler.scheduleSnoozeAt(context, snoozeUntil, isTest = false)
                    } else if (snoozeUntil != null) {
                        repository.setSnoozeUntilMillis(null)
                    }
                } else {
                    ReminderScheduler.cancelAll(context)
                    repository.setSnoozeUntilMillis(null)
                }
                CreatineWidgetProvider.requestUpdate(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
