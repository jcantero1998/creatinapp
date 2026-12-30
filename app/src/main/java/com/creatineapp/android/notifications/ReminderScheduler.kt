package com.creatineapp.android.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.domain.model.ReminderSettings
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val EXTRA_TRIGGER_TYPE = "extra_trigger_type"
    const val TRIGGER_SCHEDULED = "SCHEDULED"
    const val TRIGGER_SMART_NAG = "SMART_NAG"
    const val TRIGGER_SNOOZE = "SNOOZE"

    private const val REQ_SCHEDULED = 1001
    private const val REQ_SMART_NAG = 1002
    private const val REQ_SNOOZE = 1003

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNextMainReminder(
        context: Context,
        settings: ReminderSettings,
        todayTakenDoses: Int,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val nextTime = ReminderTimeCalculator.nextScheduledReminder(settings, now, todayTakenDoses)
        if (nextTime == null) {
            cancelAlarm(context, REQ_SCHEDULED, TRIGGER_SCHEDULED)
            return
        }
        val triggerMillis = nextTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        setAlarm(context, REQ_SCHEDULED, TRIGGER_SCHEDULED, triggerMillis)
    }

    fun scheduleSmartNag(
        context: Context,
        settings: ReminderSettings,
        todayTakenDoses: Int,
        todayNagCount: Int,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val nextTime = ReminderTimeCalculator.nextSmartNagTime(
            settings = settings,
            now = now,
            todayTakenDoses = todayTakenDoses,
            todayNagCount = todayNagCount
        )
        if (nextTime == null) {
            cancelAlarm(context, REQ_SMART_NAG, TRIGGER_SMART_NAG)
            return
        }
        val triggerMillis = nextTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        setAlarm(context, REQ_SMART_NAG, TRIGGER_SMART_NAG, triggerMillis)
    }

    fun scheduleSnooze(
        context: Context,
        snoozeMinutes: Int,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        cancelAlarm(context, REQ_SMART_NAG, TRIGGER_SMART_NAG)
        val triggerTime = now.plusMinutes(snoozeMinutes.coerceIn(5, 120).toLong())
        val triggerMillis = triggerTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        setAlarm(context, REQ_SNOOZE, TRIGGER_SNOOZE, triggerMillis)
    }

    fun cancelFollowUpAlarms(context: Context) {
        cancelAlarm(context, REQ_SMART_NAG, TRIGGER_SMART_NAG)
        cancelAlarm(context, REQ_SNOOZE, TRIGGER_SNOOZE)
    }

    fun cancelAll(context: Context) {
        cancelAlarm(context, REQ_SCHEDULED, TRIGGER_SCHEDULED)
        cancelFollowUpAlarms(context)
    }

    private fun setAlarm(
        context: Context,
        requestCode: Int,
        triggerType: String,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, requestCode, triggerType)
        val useExact = canScheduleExactAlarms(context)

        try {
            if (useExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int, triggerType: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, requestCode, triggerType)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        triggerType: String
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TRIGGER_TYPE, triggerType)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
