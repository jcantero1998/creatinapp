package com.creatineapp.android.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.creatineapp.android.MainActivity
import com.creatineapp.android.R
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.NotificationStyle
import com.creatineapp.android.domain.model.ReminderMessages
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.ui.isEnglishFor
import com.creatineapp.android.ui.withAppLanguage

object NotificationHelper {
    const val CHANNEL_HIGH = "creatine_reminders_high"
    const val CHANNEL_NORMAL = "creatine_reminders_normal"
    const val CHANNEL_SILENT = "creatine_reminders_silent"
    const val CHANNEL_STOCK = "creatine_stock_alerts"

    const val NOTIFICATION_ID_REMINDER = 2001
    const val NOTIFICATION_ID_LOW_STOCK = 2002

    const val ACTION_MARK_TAKEN = "com.creatineapp.android.ACTION_MARK_TAKEN"
    const val ACTION_SNOOZE = "com.creatineapp.android.ACTION_SNOOZE"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val EXTRA_APP_LANGUAGE = "extra_app_language"

    private const val REQ_OPEN_APP = 3001
    private const val REQ_MARK_TAKEN = 3002
    private const val REQ_SNOOZE = 3003

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannels(context: Context, language: AppLanguage = AppLanguage.SYSTEM) {
        val loc = context.withAppLanguage(language)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val highChannel = NotificationChannel(
            CHANNEL_HIGH,
            loc.getString(R.string.channel_high_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = loc.getString(R.string.channel_high_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
            setSound(defaultSound, audioAttributes)
        }

        val normalChannel = NotificationChannel(
            CHANNEL_NORMAL,
            loc.getString(R.string.channel_normal_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = loc.getString(R.string.channel_normal_desc)
            enableVibration(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            loc.getString(R.string.channel_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = loc.getString(R.string.channel_silent_desc)
            enableVibration(false)
            setSound(null, null)
        }

        val stockChannel = NotificationChannel(
            CHANNEL_STOCK,
            loc.getString(R.string.channel_stock_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = loc.getString(R.string.channel_stock_desc)
        }

        manager.createNotificationChannels(
            listOf(highChannel, normalChannel, silentChannel, stockChannel)
        )
    }

    fun showReminderNotification(
        context: Context,
        settings: ReminderSettings,
        takenToday: Int,
        isSmartNag: Boolean = false,
        nagNumber: Int = 0,
        isTest: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context, settings.appLanguage)

        val loc = context.withAppLanguage(settings.appLanguage)
        val isEn = context.isEnglishFor(settings.appLanguage)
        val channelId = settings.notificationStyle.channelId
        val doseText = "${formatGrams(settings.gramsPerDose, isEn)} g"

        val title = when {
            isTest -> loc.getString(R.string.notif_title_test)
            isSmartNag -> loc.getString(R.string.notif_title_nag, nagNumber + 1)
            settings.effectiveDosesPerDay > 1 ->
                loc.getString(R.string.notif_title_multi, takenToday + 1, settings.effectiveDosesPerDay)
            else -> loc.getString(R.string.notif_title_main)
        }
        val bodyMessage = ReminderMessages.pickReminderMessage(
            settings = settings,
            isSmartNag = isSmartNag,
            nagNumber = nagNumber,
            isEnglish = isEn
        )
        val fullText = "$bodyMessage ($doseText)"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markTakenIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_TAKEN
        }
        val markTakenPendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_MARK_TAKEN,
            markTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_SNOOZE_MINUTES, settings.snoozeMinutes)
            putExtra(EXTRA_IS_TEST, isTest)
            putExtra(EXTRA_APP_LANGUAGE, settings.appLanguage.name)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (settings.notificationStyle) {
            NotificationStyle.HIGH_PRIORITY -> NotificationCompat.PRIORITY_HIGH
            NotificationStyle.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationStyle.SILENT -> NotificationCompat.PRIORITY_LOW
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_creatine)
            .setContentTitle(title)
            .setContentText(fullText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, loc.getString(R.string.notif_action_taken), markTakenPendingIntent)
            .addAction(0, loc.getString(R.string.notif_action_snooze, settings.snoozeMinutes), snoozePendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REMINDER, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showLowStockNotification(
        context: Context,
        remainingGrams: Double,
        estimatedDays: Int,
        language: AppLanguage = AppLanguage.SYSTEM
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context, language)

        val loc = context.withAppLanguage(language)
        val isEn = context.isEnglishFor(language)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = ReminderMessages.lowStockMessage(remainingGrams, estimatedDays, isEn)

        val notification = NotificationCompat.Builder(context, CHANNEL_STOCK)
            .setSmallIcon(R.drawable.ic_notification_creatine)
            .setContentTitle(loc.getString(R.string.notif_title_low_stock))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_LOW_STOCK, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelReminderNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_REMINDER)
    }
}
