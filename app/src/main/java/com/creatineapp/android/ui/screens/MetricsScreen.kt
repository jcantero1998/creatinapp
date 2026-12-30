package com.creatineapp.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.creatineapp.android.R
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.MetricsCalculator
import com.creatineapp.android.domain.model.Achievement
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.DayStatus
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.WeeklyAdherencePoint
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.ui.CreatineUiState
import com.creatineapp.android.ui.LocalIsEnglish
import com.creatineapp.android.ui.descriptionRes
import com.creatineapp.android.ui.theme.AmberWarning
import com.creatineapp.android.ui.titleRes
import com.creatineapp.android.ui.tr
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun MetricsScreen(
    uiState: CreatineUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onLogDoseForDate: (LocalDate) -> Unit,
    onUndoDoseForDate: (LocalDate) -> Unit,
    onApplySuggestedTime: (LocalTime) -> Unit,
    onRefillStock: (Double) -> Unit,
    onSetStockRemaining: (Double) -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    val metrics = uiState.metrics
    val settings = uiState.settings
    val today = LocalDate.now()
    val recordsByDate = remember(uiState.records) { uiState.records.groupBy { it.date } }

    var showRefillDialog by remember { mutableStateOf(false) }
    var showAdjustStockDialog by remember { mutableStateOf(false) }
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Summary, 1 = Analysis

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr(R.string.metrics_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tr(
                        if (selectedSection == 0) R.string.metrics_subtitle_summary
                        else R.string.metrics_subtitle_analysis
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(tr(R.string.metrics_seg_summary), tr(R.string.metrics_seg_analysis)).forEachIndexed { index, label ->
                        val active = selectedSection == index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedSection = index },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (selectedSection == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiCard(
                            modifier = Modifier.weight(1f),
                            label = tr(R.string.home_current_streak),
                            value = "${metrics.currentStreak}",
                            unit = tr(if (metrics.currentStreak == 1) R.string.unit_day_singular else R.string.unit_day_plural),
                            highlight = metrics.currentStreak > 0
                        )
                        KpiCard(
                            modifier = Modifier.weight(1f),
                            label = tr(R.string.home_best_streak_sub, metrics.bestStreak, "").substringBefore(":"),
                            value = "${metrics.bestStreak}",
                            unit = tr(if (metrics.bestStreak == 1) R.string.unit_day_singular else R.string.unit_day_plural),
                            highlight = false
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiCard(
                            modifier = Modifier.weight(1f),
                            label = tr(R.string.metrics_total_consumed),
                            value = formatGrams(metrics.totalGramsConsumed, isEnglish),
                            unit = tr(R.string.unit_grams),
                            highlight = false
                        )
                        KpiCard(
                            modifier = Modifier.weight(1f),
                            label = tr(R.string.metrics_completed_days),
                            value = "${metrics.totalCompletedDays}",
                            unit = tr(R.string.metrics_doses_count, metrics.totalDosesLogged),
                            highlight = false
                        )
                    }
                }
            }

            item {
                MonthlyCalendarCard(
                    month = uiState.selectedMonth,
                    selectedDate = uiState.selectedDate,
                    today = today,
                    isEnglish = isEnglish,
                    recordsByDate = recordsByDate,
                    uiState = uiState,
                    onSelectMonth = onSelectMonth,
                    onSelectDate = onSelectDate,
                    onLogDoseForDate = onLogDoseForDate,
                    onUndoDoseForDate = onUndoDoseForDate
                )
            }

            item {
                StockControlCard(
                    stockEnabled = settings.stockEnabled,
                    remainingGrams = settings.stockRemainingGrams,
                    totalGrams = settings.containerTotalGrams,
                    estimatedDaysRemaining = metrics.estimatedDaysRemaining,
                    isLowStock = metrics.isLowStock,
                    isEnglish = isEnglish,
                    containerHistory = uiState.containerHistory,
                    onOpenRefill = { showRefillDialog = true },
                    onOpenAdjust = { showAdjustStockDialog = true }
                )
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = tr(R.string.metrics_adherence_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AdherenceBarRow(tr(R.string.metrics_adherence_7d), metrics.adherence7Days)
                        AdherenceBarRow(tr(R.string.metrics_adherence_30d), metrics.adherence30Days)
                        AdherenceBarRow(tr(R.string.metrics_adherence_all), metrics.adherenceAllTime)
                    }
                }
            }

            if (metrics.weeklyAdherence.isNotEmpty()) {
                item {
                    WeeklyAdherenceChartCard(points = metrics.weeklyAdherence)
                }
            }

            item {
                if (metrics.averageIntakeTime != null) {
                    AverageIntakeTimeCard(
                        averageTime = metrics.averageIntakeTime,
                        configuredHour = settings.reminderHour,
                        configuredMinute = settings.reminderMinute,
                        suggestedTime = metrics.suggestedReminderTime,
                        onApplySuggestedTime = onApplySuggestedTime
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = tr(R.string.metrics_avg_time_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (metrics.achievements.isNotEmpty()) {
                item {
                    AchievementsCard(achievements = metrics.achievements)
                }
            }
        }
    }

    if (showRefillDialog) {
        StockAmountDialog(
            title = tr(R.string.metrics_dialog_refill_title),
            description = tr(R.string.metrics_dialog_refill_desc),
            initialValue = settings.containerTotalGrams,
            confirmLabel = tr(R.string.metrics_dialog_refill_confirm),
            onDismiss = { showRefillDialog = false },
            onConfirm = { amount ->
                onRefillStock(amount)
                showRefillDialog = false
            }
        )
    }

    if (showAdjustStockDialog) {
        StockAmountDialog(
            title = tr(R.string.metrics_dialog_adjust_title),
            description = tr(R.string.metrics_dialog_adjust_desc),
            initialValue = settings.stockRemainingGrams,
            confirmLabel = tr(R.string.action_save),
            onDismiss = { showAdjustStockDialog = false },
            onConfirm = { amount ->
                onSetStockRemaining(amount)
                showAdjustStockDialog = false
            }
        )
    }
}

@Composable
private fun AverageIntakeTimeCard(
    averageTime: LocalTime,
    configuredHour: Int,
    configuredMinute: Int,
    suggestedTime: LocalTime?,
    onApplySuggestedTime: (LocalTime) -> Unit
) {
    val avgStr = DateFormatting.formatHourMinute(averageTime.hour, averageTime.minute)
    val confStr = DateFormatting.formatHourMinute(configuredHour, configuredMinute)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = tr(R.string.metrics_avg_time_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = tr(R.string.metrics_avg_time_body, avgStr),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (suggestedTime != null) {
                val sugStr = DateFormatting.formatHourMinute(suggestedTime.hour, suggestedTime.minute)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr(R.string.metrics_avg_time_suggest, confStr, sugStr),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onApplySuggestedTime(suggestedTime) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(tr(R.string.metrics_avg_time_apply))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyAdherenceChartCard(points: List<WeeklyAdherencePoint>) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = tr(R.string.metrics_weekly_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceAtMost(36.dp.toPx())
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                points.forEachIndexed { index, point ->
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    val ratio = (point.adherencePercent / 100f).coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val barHeight = (size.height * ratio).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            color = if (point.adherencePercent >= 80f) barColor else barColor.copy(alpha = 0.72f),
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${point.adherencePercent.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = point.weekLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsCard(achievements: List<Achievement>) {
    val unlockedCount = achievements.count { it.unlocked }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = AmberWarning
                    )
                    Text(
                        text = tr(R.string.metrics_achievements_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "$unlockedCount/${achievements.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                achievements.forEach { achievement ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (achievement.unlocked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.width(142.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (achievement.unlocked) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (achievement.unlocked) Icons.Rounded.Check else Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (achievement.unlocked) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "${achievement.currentProgress}/${achievement.targetProgress}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (achievement.unlocked) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = tr(achievement.id.titleRes()),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (achievement.unlocked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                            Text(
                                text = tr(achievement.id.descriptionRes()),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (achievement.unlocked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2
                            )
                            if (!achievement.unlocked) {
                                val prog = if (achievement.targetProgress > 0) {
                                    (achievement.currentProgress.toFloat() / achievement.targetProgress.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    unit: String,
    highlight: Boolean
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (highlight) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdherenceBarRow(label: String, percent: Float) {
    val clamped = percent.coerceIn(0f, 100f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${clamped.toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun MonthlyCalendarCard(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    isEnglish: Boolean,
    recordsByDate: Map<LocalDate, List<IntakeRecord>>,
    uiState: CreatineUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onLogDoseForDate: (LocalDate) -> Unit,
    onUndoDoseForDate: (LocalDate) -> Unit
) {
    val monthTitle = DateFormatting.formatMonthYear(month, isEnglish)
    val earliestDate = remember(uiState.records, today) {
        uiState.records.minOfOrNull { it.date } ?: today
    }
    val firstDayOfMonth = month.atDay(1)
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val totalCells = leadingBlanks + daysInMonth
    val weeks = (totalCells + 6) / 7

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSelectMonth(month.minusMonths(1)) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = tr(R.string.metrics_prev_month_cd))
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = { onSelectMonth(month.plusMonths(1)) },
                    enabled = month.isBefore(YearMonth.from(today))
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = tr(R.string.metrics_next_month_cd))
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                DateFormatting.weekdayHeaders(isEnglish).forEach { header ->
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (week in 0 until weeks) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (dow in 0 until 7) {
                            val cellIndex = week * 7 + dow
                            val dayNum = cellIndex - leadingBlanks + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellDate = month.atDay(dayNum)
                                val status = MetricsCalculator.dayStatus(
                                    date = cellDate,
                                    today = today,
                                    recordsByDate = recordsByDate,
                                    settings = uiState.settings,
                                    earliestRecordDate = earliestDate
                                )
                                val isSelected = cellDate == selectedDate
                                val canSelect = !cellDate.isAfter(today)

                                val (bgColor, txtColor) = when (status) {
                                    DayStatus.COMPLETED -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
                                    DayStatus.PARTIAL -> AmberWarning to Color(0xFF2B1900)
                                    DayStatus.MISSED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                                    DayStatus.PENDING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) to MaterialTheme.colorScheme.primary
                                    DayStatus.REST_DAY -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                                    DayStatus.FUTURE -> Color.Transparent to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(bgColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else if (cellDate == today) {
                                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = canSelect) { onSelectDate(cellDate) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = txtColor,
                                        fontWeight = if (cellDate == today || isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
            ) {
                LegendDot(MaterialTheme.colorScheme.primary, tr(R.string.metrics_legend_done))
                LegendDot(AmberWarning, tr(R.string.metrics_legend_partial))
                LegendDot(MaterialTheme.colorScheme.errorContainer, tr(R.string.metrics_legend_missed))
                LegendDot(MaterialTheme.colorScheme.surfaceContainerHigh, tr(R.string.metrics_legend_rest))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val selectedRecords = recordsByDate[selectedDate].orEmpty()
            val selectedLabel = DateFormatting.formatDayMonth(selectedDate, isEnglish)
            val totalGrams = selectedRecords.sumOf { it.grams }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (selectedDate == today) tr(R.string.metrics_today_label, selectedLabel) else selectedLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedRecords.isEmpty()) {
                    Text(
                        text = tr(
                            if (selectedDate.toString() in uiState.settings.pausedDatesIso) {
                                R.string.metrics_paused_day
                            } else {
                                R.string.metrics_no_records_day
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val timesText = selectedRecords.joinToString(" · ") { rec ->
                        val localTime = Instant.ofEpochMilli(rec.timestampEpochMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                        DateFormatting.formatHourMinute(localTime.hour, localTime.minute)
                    }
                    val doseUnit = tr(
                        if (selectedRecords.size == 1) R.string.unit_dose_singular else R.string.unit_dose_plural
                    )
                    Text(
                        text = "${selectedRecords.size} $doseUnit (${formatGrams(totalGrams, isEnglish)} g) · $timesText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!selectedDate.isAfter(today)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { onLogDoseForDate(selectedDate) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(R.string.metrics_log_dose))
                        }
                        if (selectedRecords.isNotEmpty()) {
                            TextButton(onClick = { onUndoDoseForDate(selectedDate) }) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr(R.string.action_undo))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StockControlCard(
    stockEnabled: Boolean,
    remainingGrams: Double,
    totalGrams: Double,
    estimatedDaysRemaining: Int,
    isLowStock: Boolean,
    isEnglish: Boolean,
    containerHistory: List<ContainerHistoryEntry>,
    onOpenRefill: () -> Unit,
    onOpenAdjust: () -> Unit
) {
    val ratio = if (totalGrams > 0.0) (remainingGrams / totalGrams).toFloat().coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = tr(R.string.metrics_stock_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!stockEnabled) {
                Text(
                    text = tr(R.string.metrics_stock_disabled_msg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${formatGrams(remainingGrams, isEnglish)} g / ${formatGrams(totalGrams, isEnglish)} g",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(R.string.metrics_stock_days_est, estimatedDaysRemaining),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }

                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )

                if (isLowStock) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(R.string.metrics_stock_low_banner),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenRefill,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(R.string.metrics_stock_refill_btn))
                    }
                    OutlinedButton(
                        onClick = onOpenAdjust,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr(R.string.metrics_stock_adjust_btn))
                    }
                }

                if (containerHistory.isNotEmpty()) {
                    var showHistory by remember { mutableStateOf(false) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val avgDays = containerHistory.map { it.daysLasted }.average().roundToInt()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showHistory = !showHistory }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(R.string.metrics_stock_history_header, containerHistory.size, avgDays),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (showHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showHistory) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            containerHistory.take(5).forEach { entry ->
                                val endLabel = DateFormatting.formatShortMonthYear(entry.endDate, isEnglish)
                                Text(
                                    text = tr(
                                        R.string.metrics_stock_history_item,
                                        formatGrams(entry.totalGrams, isEnglish),
                                        entry.daysLasted,
                                        endLabel
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockAmountDialog(
    title: String,
    description: String,
    initialValue: Double,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var inputText by remember { mutableStateOf(formatGrams(initialValue, isEnglish = true)) }
    val presets = listOf(300.0, 500.0, 1000.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = inputText.toDoubleOrNull() == preset,
                            onClick = { inputText = preset.toInt().toString() },
                            label = { Text("${preset.toInt()} g") }
                        )
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        if (raw.all { it.isDigit() || it == '.' || it == ',' }) {
                            inputText = raw
                        }
                    },
                    label = { Text(tr(R.string.metrics_dialog_grams_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = inputText.replace(',', '.').toDoubleOrNull()
                    if (parsed != null && parsed >= 0.0) {
                        onConfirm(parsed)
                    }
                }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(R.string.action_cancel)) }
        }
    )
}
