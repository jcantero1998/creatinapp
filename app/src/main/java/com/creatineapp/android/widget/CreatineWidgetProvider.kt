package com.creatineapp.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.MainActivity
import com.creatineapp.android.R
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.notifications.NotificationActionReceiver
import com.creatineapp.android.notifications.NotificationHelper
import com.creatineapp.android.tile.CreatineTileService
import com.creatineapp.android.ui.isEnglishFor
import com.creatineapp.android.ui.withAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class CreatineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val REQ_WIDGET_OPEN = 4001
        private const val REQ_WIDGET_LOG = 4002

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, CreatineWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    updateWidgets(appContext, manager, ids)
                }
            }
            CreatineTileService.requestRefresh(appContext)
        }

        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as CreatineApplication
            val repo = app.repository
            val settings = repo.getSettings()
            val records = repo.getRecords()
            val history = repo.getContainerHistory()
            val loc = context.withAppLanguage(settings.appLanguage)
            val isEn = context.isEnglishFor(settings.appLanguage)

            val metrics = MetricsCalculator.calculate(
                records = records,
                settings = settings,
                today = LocalDate.now(),
                containerHistory = history,
                isEnglish = isEn
            )

            val isDone = metrics.todayTakenDoses >= metrics.todayTargetDoses && metrics.todayTargetDoses > 0
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                REQ_WIDGET_OPEN,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val logIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationHelper.ACTION_MARK_TAKEN
            }
            val logPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_WIDGET_LOG,
                logIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dayUnit = loc.getString(
                if (metrics.currentStreak == 1) R.string.unit_day_singular else R.string.unit_day_plural
            )
            val streakText = "🔥 ${metrics.currentStreak} $dayUnit"
            val statusText = when {
                isDone -> loc.getString(R.string.widget_done_status, formatGrams(metrics.todayGramsTaken, isEn))
                metrics.isPausedToday -> loc.getString(
                    R.string.widget_paused_status,
                    metrics.todayTakenDoses,
                    metrics.todayTargetDoses
                )
                else -> loc.getString(
                    R.string.widget_pending_status,
                    metrics.todayTakenDoses,
                    metrics.todayTargetDoses,
                    formatGrams(metrics.todayGramsTaken, isEn),
                    formatGrams(metrics.todayTargetGrams, isEn)
                )
            }

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_creatine).apply {
                    setTextViewText(R.id.widget_streak, streakText)
                    setTextViewText(R.id.widget_status, statusText)
                    setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

                    if (isDone) {
                        setTextViewText(R.id.widget_action_btn, loc.getString(R.string.widget_btn_done))
                        setInt(R.id.widget_action_btn, "setBackgroundResource", R.drawable.widget_btn_done_bg)
                        setTextColor(R.id.widget_action_btn, Color.parseColor("#9EF7DC"))
                        setOnClickPendingIntent(R.id.widget_action_btn, openPendingIntent)
                    } else {
                        setTextViewText(R.id.widget_action_btn, "+${formatGrams(settings.gramsPerDose, isEn)} g")
                        setInt(R.id.widget_action_btn, "setBackgroundResource", R.drawable.widget_btn_bg)
                        setTextColor(R.id.widget_action_btn, Color.parseColor("#002117"))
                        setOnClickPendingIntent(R.id.widget_action_btn, logPendingIntent)
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
