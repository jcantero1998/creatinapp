package com.creatineapp.android.tile

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.creatineapp.android.CreatineApplication
import com.creatineapp.android.R
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.notifications.NotificationHelper
import com.creatineapp.android.notifications.ReminderScheduler
import com.creatineapp.android.ui.isEnglishFor
import com.creatineapp.android.ui.withAppLanguage
import com.creatineapp.android.widget.CreatineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class CreatineTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        serviceScope.launch {
            refreshTileState()
        }
    }

    override fun onClick() {
        super.onClick()
        serviceScope.launch {
            val app = applicationContext as CreatineApplication
            val repo = app.repository
            val today = LocalDate.now()
            val now = LocalDateTime.now()

            repo.applyAutoLoadingTransitionIfNeeded(today)
            val result = repo.logDose(date = today)
            if (result.isDailyGoalCompleted) {
                NotificationHelper.cancelReminderNotification(app)
                ReminderScheduler.cancelFollowUpAlarms(app)
                repo.resetNagCount(today)
            }
            if (result.settings.enabled) {
                ReminderScheduler.scheduleNextMainReminder(
                    context = app,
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
                    context = app,
                    remainingGrams = result.settings.stockRemainingGrams,
                    estimatedDays = daysLeft,
                    language = result.settings.appLanguage
                )
            }

            refreshTileState()
            CreatineWidgetProvider.requestUpdate(app)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun refreshTileState() {
        val tile = qsTile ?: return
        val app = applicationContext as CreatineApplication
        val repo = app.repository
        val settings = repo.getSettings()
        val records = repo.getRecords()
        val loc = app.withAppLanguage(settings.appLanguage)
        val isEn = app.isEnglishFor(settings.appLanguage)
        val metrics = MetricsCalculator.calculate(
            records = records,
            settings = settings,
            today = LocalDate.now(),
            isEnglish = isEn
        )
        val isDone = metrics.todayTakenDoses >= metrics.todayTargetDoses && metrics.todayTargetDoses > 0

        tile.label = loc.getString(R.string.tile_label)
        tile.state = if (isDone) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isDone -> loc.getString(R.string.tile_sub_done, metrics.currentStreak)
                metrics.isPausedToday -> loc.getString(R.string.tile_sub_paused)
                else -> loc.getString(R.string.tile_sub_pending, formatGrams(settings.gramsPerDose, isEn))
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestRefresh(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, CreatineTileService::class.java)
                )
            } catch (_: Exception) {
                // Ignore if system refuses refresh outside foreground/eligible state
            }
        }
    }
}
