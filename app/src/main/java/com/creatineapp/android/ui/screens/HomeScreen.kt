package com.creatineapp.android.ui.screens

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.creatineapp.android.R
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.model.DayStatus
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.ui.CreatineUiState
import com.creatineapp.android.ui.LocalIsEnglish
import com.creatineapp.android.ui.theme.AmberWarning
import com.creatineapp.android.ui.theme.CyanSecondaryDark
import com.creatineapp.android.ui.theme.EmeraldPrimaryDark
import com.creatineapp.android.ui.tr
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    uiState: CreatineUiState,
    hasNotificationPermission: Boolean,
    canExactAlarm: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onLogDose: () -> Unit,
    onUndoDose: () -> Unit,
    onResumeReminders: () -> Unit,
    onDismissCelebration: () -> Unit,
    onOpenMetrics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    val today = LocalDate.now()
    val metrics = uiState.metrics
    val settings = uiState.settings
    val dateLabel = DateFormatting.formatFullDate(today, isEnglish)

    val progress = if (metrics.todayTargetDoses > 0) {
        (metrics.todayTakenDoses.toFloat() / metrics.todayTargetDoses.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isGoalDone = metrics.todayTakenDoses >= metrics.todayTargetDoses && metrics.todayTargetDoses > 0

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (metrics.isPausedToday) {
                val untilDate = settings.pauseUntilDateIso
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?.let { DateFormatting.formatDayMonth(it, isEnglish) }
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PauseCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(R.string.home_pause_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (untilDate != null) {
                                        tr(R.string.home_pause_until, untilDate)
                                    } else {
                                        tr(R.string.home_pause_today)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            TextButton(onClick = onResumeReminders) {
                                Text(tr(R.string.action_resume))
                            }
                        }
                    }
                }
            }

            if (metrics.loadingDayNumber != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSettings)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            val suffix = if (settings.autoSwitchToMaintenance) tr(R.string.home_loading_auto_suffix) else ""
                            Text(
                                text = tr(R.string.home_loading_banner, metrics.loadingDayNumber, settings.loadingDurationDays) + suffix,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (!hasNotificationPermission) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(R.string.home_notifications_off_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = tr(R.string.home_notifications_off_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Button(
                                onClick = onRequestNotificationPermission,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(tr(R.string.action_enable))
                            }
                        }
                    }
                }
            }

            if (settings.enabled && hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(R.string.home_exact_alarm_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = tr(R.string.home_exact_alarm_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            TextButton(onClick = onOpenExactAlarmSettings) {
                                Text(tr(R.string.action_allow))
                            }
                        }
                    }
                }
            }

            item {
                HeroDoseCard(
                    progress = progress,
                    takenDoses = metrics.todayTakenDoses,
                    targetDoses = metrics.todayTargetDoses,
                    takenGrams = metrics.todayGramsTaken,
                    targetGrams = metrics.todayTargetGrams,
                    gramsPerDose = settings.gramsPerDose,
                    isGoalDone = isGoalDone,
                    nextReminder = uiState.nextReminder,
                    snoozedUntil = uiState.snoozedUntil,
                    remindersEnabled = settings.enabled,
                    isPausedToday = metrics.isPausedToday,
                    today = today,
                    isEnglish = isEnglish,
                    onLogDose = onLogDose,
                    onUndoDose = onUndoDose,
                    onOpenSettings = onOpenSettings
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val streakUnit = tr(
                        if (metrics.currentStreak == 1) R.string.unit_day_singular else R.string.unit_day_plural
                    )
                    val bestUnit = tr(
                        if (metrics.bestStreak == 1) R.string.unit_day_singular else R.string.unit_day_plural
                    )
                    QuickStatCard(
                        modifier = Modifier.weight(1f),
                        title = tr(R.string.home_current_streak),
                        value = "${metrics.currentStreak} $streakUnit",
                        subtitle = tr(R.string.home_best_streak_sub, metrics.bestStreak, bestUnit),
                        icon = Icons.Rounded.LocalFireDepartment,
                        accentColor = if (metrics.currentStreak > 0) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                        highlighted = false,
                        onClick = onOpenMetrics
                    )

                    val stockSubtitle = if (settings.stockEnabled) {
                        if (metrics.isLowStock) tr(R.string.home_stock_low_sub, metrics.estimatedDaysRemaining)
                        else tr(R.string.home_stock_days_sub, metrics.estimatedDaysRemaining)
                    } else {
                        tr(R.string.home_stock_disabled_sub)
                    }
                    QuickStatCard(
                        modifier = Modifier.weight(1f),
                        title = tr(R.string.home_stock_title),
                        value = if (settings.stockEnabled) "${formatGrams(settings.stockRemainingGrams, isEnglish)} g" else "—",
                        subtitle = stockSubtitle,
                        icon = if (metrics.isLowStock) Icons.Rounded.WarningAmber else Icons.Rounded.Inventory2,
                        accentColor = if (metrics.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        highlighted = metrics.isLowStock,
                        onClick = onOpenMetrics
                    )
                }
            }

            item {
                LastSevenDaysCard(
                    uiState = uiState,
                    today = today,
                    isEnglish = isEnglish,
                    onClick = onOpenMetrics
                )
            }
        }

        if (uiState.showCelebration) {
            CelebrationOverlay(onFinished = onDismissCelebration)
        }
    }
}

@Composable
private fun CelebrationOverlay(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val colors = listOf(
        EmeraldPrimaryDark,
        CyanSecondaryDark,
        AmberWarning,
        Color(0xFFA78BFA),
        Color(0xFFF472B6)
    )

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = progress.value
        val center = Offset(size.width / 2f, size.height * 0.36f)
        val maxRadius = size.minDimension * 0.52f
        val alpha = (1f - t * 0.9f).coerceIn(0f, 1f)
        val particleCount = 26

        for (i in 0 until particleCount) {
            val angle = (2.0 * Math.PI * i) / particleCount + (i % 3) * 0.14
            val speed = 0.55f + (i % 5) * 0.14f
            val dist = maxRadius * t * speed
            val gravity = t * t * 140f
            val x = center.x + (cos(angle) * dist).toFloat()
            val y = center.y + (sin(angle) * dist).toFloat() + gravity
            val radius = (9f - t * 4f).coerceAtLeast(3f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun HeroDoseCard(
    progress: Float,
    takenDoses: Int,
    targetDoses: Int,
    takenGrams: Double,
    targetGrams: Double,
    gramsPerDose: Double,
    isGoalDone: Boolean,
    nextReminder: LocalDateTime?,
    snoozedUntil: LocalDateTime?,
    remindersEnabled: Boolean,
    isPausedToday: Boolean,
    today: LocalDate,
    isEnglish: Boolean,
    onLogDose: () -> Unit,
    onUndoDose: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 550),
        label = "doseProgress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringColor = if (isGoalDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(184.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 16.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (animatedProgress > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$takenDoses/$targetDoses",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            if (targetDoses == 1) R.string.home_dose_today_singular else R.string.home_dose_today_plural
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${formatGrams(takenGrams, isEnglish)} / ${formatGrams(targetGrams, isEnglish)} g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ringColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isGoalDone) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = tr(R.string.home_goal_done),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    OutlinedButton(onClick = onLogDose) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(R.string.home_add_another))
                    }
                    TextButton(onClick = onUndoDose) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(R.string.home_undo_last))
                    }
                }
            } else {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLogDose()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(R.string.home_log_dose_btn, formatGrams(gramsPerDose, isEnglish)),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (takenDoses > 0) {
                    TextButton(onClick = onUndoDose) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(R.string.home_undo_last_dose))
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenSettings),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            snoozedUntil != null -> Icons.Rounded.Snooze
                            remindersEnabled && !isPausedToday -> Icons.Rounded.NotificationsActive
                            else -> Icons.Rounded.NotificationsOff
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (remindersEnabled && !isPausedToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (snoozedUntil != null) {
                            tr(
                                R.string.home_snoozed_until,
                                DateFormatting.formatHourMinute(snoozedUntil.hour, snoozedUntil.minute)
                            )
                        } else {
                            DateFormatting.formatNextReminderLabel(
                                enabled = remindersEnabled,
                                nextReminder = nextReminder,
                                today = today,
                                isEnglish = isEnglish
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (highlighted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LastSevenDaysCard(
    uiState: CreatineUiState,
    today: LocalDate,
    isEnglish: Boolean,
    onClick: () -> Unit
) {
    val recordsByDate = uiState.records.groupBy { it.date }
    val earliestDate = uiState.records.minOfOrNull { it.date } ?: today
    val days = (6L downTo 0L).map { today.minusDays(it) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(R.string.home_last_7_days),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(R.string.home_consistency_pct, uiState.metrics.adherence7Days.toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    val status = MetricsCalculator.dayStatus(
                        date = day,
                        today = today,
                        recordsByDate = recordsByDate,
                        settings = uiState.settings,
                        earliestRecordDate = earliestDate
                    )
                    val isToday = day == today
                    val (bgColor, textColor, borderColor) = when (status) {
                        DayStatus.COMPLETED -> Triple(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onPrimary,
                            Color.Transparent
                        )
                        DayStatus.PARTIAL -> Triple(
                            AmberWarning,
                            Color(0xFF2B1900),
                            Color.Transparent
                        )
                        DayStatus.MISSED -> Triple(
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer,
                            Color.Transparent
                        )
                        DayStatus.PENDING -> Triple(
                            Color.Transparent,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary
                        )
                        DayStatus.REST_DAY, DayStatus.FUTURE -> Triple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            Color.Transparent
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = DateFormatting.weekdayInitial(day.dayOfWeek, isEnglish),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(bgColor)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(2.dp, borderColor, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (status == DayStatus.COMPLETED) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = tr(R.string.home_completed_cd),
                                    tint = textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
