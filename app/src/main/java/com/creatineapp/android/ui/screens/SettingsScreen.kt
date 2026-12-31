package com.creatineapp.android.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.creatineapp.android.R
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.ReminderTimeCalculator
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.NotificationStyle
import com.creatineapp.android.domain.model.ReminderMessages
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.ui.LocalIsEnglish
import com.creatineapp.android.ui.LocalLocalizedContext
import com.creatineapp.android.ui.components.CustomNumberInputDialog
import com.creatineapp.android.ui.components.CustomizableGramsChipRow
import com.creatineapp.android.ui.components.CustomizableIntChipRow
import com.creatineapp.android.ui.descriptionRes
import com.creatineapp.android.ui.labelRes
import com.creatineapp.android.ui.tr
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: ReminderSettings,
    hasNotificationPermission: Boolean,
    canExactAlarm: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatteryOptimizationSettings: () -> Unit,
    onUpdateSettings: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onAddReminderTime: (Int, Int) -> Unit,
    onUpdateReminderTime: (Int, Int, Int) -> Unit,
    onRemoveReminderTime: (Int) -> Unit,
    onPauseReminders: (Int) -> Unit,
    onResumeReminders: () -> Unit,
    onAddCustomPhrase: (String) -> Unit,
    onRemoveCustomPhrase: (String) -> Unit,
    onMuteBuiltinPhrase: (String) -> Unit,
    onRestoreMutedPhrases: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onRestartOnboarding: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    val locCtx = LocalLocalizedContext.current

    var editingTimeIndex by remember { mutableStateOf<Int?>(null) }
    var showAddTimePicker by remember { mutableStateOf(false) }
    var showQuietTimePicker by remember { mutableStateOf(false) }
    var showCustomPauseDialog by remember { mutableStateOf(false) }
    var newPhraseInput by remember { mutableStateOf("") }

    var expandSmartOptions by rememberSaveable { mutableStateOf(false) }
    var expandStyleAndPhrases by rememberSaveable {
        mutableStateOf(settings.reminderTone == ReminderTone.CUSTOM)
    }
    var expandStockAndBackup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.reminderTone) {
        if (settings.reminderTone == ReminderTone.CUSTOM) {
            expandStyleAndPhrases = true
        }
    }

    val today = LocalDate.now()
    val isPausedToday = ReminderTimeCalculator.isPausedOn(settings, today)
    val weekdayLabels = DateFormatting.weekdayHeaders(isEnglish)

    val displayedReminderTimes = remember(
        settings.customReminderTimes,
        settings.reminderHour,
        settings.reminderMinute
    ) {
        if (settings.customReminderTimes.isNotEmpty()) {
            ReminderTimeCalculator.parseCustomTimes(settings.customReminderTimes)
        } else {
            listOf(LocalTime.of(settings.reminderHour, settings.reminderMinute))
        }
    }

    val quietTimeLabel = DateFormatting.formatHourMinute(settings.quietStartHour, settings.quietStartMinute)
    val smartOptionsSummary = buildString {
        append(
            if (settings.smartNagEnabled) tr(R.string.settings_summary_nag_on, settings.smartNagIntervalMinutes)
            else tr(R.string.settings_summary_nag_off)
        )
        append(" · ")
        append(
            if (settings.quietHoursEnabled) tr(R.string.settings_summary_quiet_on, quietTimeLabel)
            else tr(R.string.settings_summary_quiet_off)
        )
        if (isPausedToday) {
            append(" · ")
            append(tr(R.string.settings_summary_paused))
        }
    }
    val customCountText = if (settings.customPhrases.size == 1) {
        tr(R.string.settings_summary_custom_one)
    } else {
        tr(R.string.settings_summary_custom_many, settings.customPhrases.size)
    }
    val styleAndPhrasesSummary = "${tr(settings.notificationStyle.labelRes())} · $customCountText"
    val langLabel = tr(settings.appLanguage.labelRes())
    val themeLabel = tr(settings.themeMode.labelRes())
    val stockSummary = if (settings.stockEnabled) {
        "$langLabel · $themeLabel · ${formatGrams(settings.containerTotalGrams, isEnglish)} g"
    } else {
        "$langLabel · $themeLabel"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = tr(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Essential Card 1: Daily reminder (supports any number of exact custom times)
        item {
            SectionCard(
                title = tr(R.string.settings_card_daily),
                icon = Icons.Rounded.Schedule
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(R.string.settings_enable_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(if (settings.enabled) R.string.settings_enable_on else R.string.settings_enable_off),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(enabled = checked) }
                        }
                    )
                }

                if (isPausedToday) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr(R.string.settings_paused_inline),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            TextButton(onClick = onResumeReminders) {
                                Text(tr(R.string.action_resume))
                            }
                        }
                    }
                }

                if (displayedReminderTimes.size == 1) {
                    val only = displayedReminderTimes.first()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingTimeIndex = 0 },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = tr(R.string.settings_main_time_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateFormatting.formatHourMinute(only.hour, only.minute),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(onClick = { editingTimeIndex = 0 }) {
                                    Text(tr(R.string.action_change))
                                }
                                TextButton(onClick = { showAddTimePicker = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(tr(R.string.custom_add_time))
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${tr(R.string.custom_reminder_times_label)} (${displayedReminderTimes.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            displayedReminderTimes.forEachIndexed { index, time ->
                                InputChip(
                                    selected = true,
                                    onClick = { editingTimeIndex = index },
                                    label = {
                                        Text(
                                            text = DateFormatting.formatHourMinute(time.hour, time.minute),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr(R.string.custom_remove_time_cd),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveReminderTime(index) }
                                        )
                                    }
                                )
                            }
                            if (displayedReminderTimes.size < 8) {
                                FilterChip(
                                    selected = false,
                                    onClick = { showAddTimePicker = true },
                                    label = { Text(tr(R.string.custom_add_time)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(R.string.settings_active_days),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = {
                                    onUpdateSettings { it.copy(activeDays = setOf(1, 2, 3, 4, 5, 6, 7)) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text(tr(R.string.settings_days_all)) }
                            TextButton(
                                onClick = {
                                    onUpdateSettings { it.copy(activeDays = setOf(1, 2, 3, 4, 5)) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text(tr(R.string.settings_days_weekdays)) }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { isoDay ->
                            val label = weekdayLabels[isoDay - 1]
                            val selected = isoDay in settings.activeDays
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateSettings { current ->
                                        val nextDays = current.activeDays.toMutableSet()
                                        if (selected) nextDays.remove(isoDay) else nextDays.add(isoDay)
                                        current.copy(activeDays = nextDays)
                                    }
                                },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }
                }
            }
        }

        // Essential Card 2: Messages & test
        item {
            SectionCard(
                title = tr(R.string.settings_card_messages),
                icon = Icons.Rounded.NotificationsActive
            ) {
                if (!hasNotificationPermission) {
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(R.string.settings_allow_notifications_btn))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderTone.entries.forEach { tone ->
                        FilterChip(
                            selected = settings.reminderTone == tone,
                            onClick = {
                                onUpdateSettings { it.copy(reminderTone = tone) }
                            },
                            label = { Text(tr(tone.labelRes())) }
                        )
                    }
                }

                val pool = remember(
                    settings.reminderTone,
                    settings.mutedBuiltinPhrases,
                    settings.customPhrases,
                    isEnglish
                ) {
                    ReminderMessages.activePoolFor(settings, isEnglish)
                }
                var previewIndex by remember(settings.reminderTone, isEnglish) { mutableIntStateOf(0) }
                val sampleText = pool.getOrElse(previewIndex % pool.size.coerceAtLeast(1)) { "" }
                val isBuiltinSample = ReminderMessages.isBuiltinPhrase(sampleText)

                if (sampleText.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "«$sampleText»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isBuiltinSample) {
                                    TextButton(
                                        onClick = { onMuteBuiltinPhrase(sampleText) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr(R.string.settings_mute_phrase))
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (pool.isNotEmpty()) {
                                            previewIndex = (previewIndex + 1) % pool.size
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr(R.string.settings_another_phrase))
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onSendTestNotification,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr(R.string.settings_test_btn))
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = tr(R.string.settings_exact_alarm_tip),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenExactAlarmSettings) {
                                Text(tr(R.string.action_allow))
                            }
                        }
                    }
                }

                if (settings.enabled && !isBatteryUnrestricted) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryAlert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tr(R.string.settings_battery_tip),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenBatteryOptimizationSettings) {
                                Text(tr(R.string.action_settings))
                            }
                        }
                    }
                }
            }
        }

        // Essential Card 3: Your dose (any custom grams + loading customization)
        item {
            SectionCard(
                title = tr(R.string.settings_card_dose),
                icon = Icons.Rounded.FitnessCenter
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DosePhase.entries.forEach { phase ->
                        FilterChip(
                            selected = settings.dosePhase == phase,
                            onClick = {
                                onUpdateSettings { current ->
                                    current.copy(
                                        dosePhase = phase,
                                        dosesPerDay = if (phase == DosePhase.MAINTENANCE) {
                                            1
                                        } else {
                                            current.dosesPerDay.coerceIn(2, 8).let { if (it < 2) 4 else it }
                                        },
                                        loadingStartDateIso = if (phase == DosePhase.LOADING) {
                                            current.loadingStartDateIso ?: today.toString()
                                        } else {
                                            null
                                        },
                                        customReminderTimes = if (phase == DosePhase.MAINTENANCE && current.customReminderTimes.size > 1) {
                                            emptyList()
                                        } else {
                                            current.customReminderTimes
                                        }
                                    )
                                }
                            },
                            label = { Text(tr(phase.labelRes())) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                CustomizableGramsChipRow(
                    presets = listOf(3.0, 5.0, 10.0),
                    selectedValue = settings.gramsPerDose,
                    minValue = 0.5,
                    maxValue = 50.0,
                    dialogTitle = tr(R.string.custom_dialog_grams_title),
                    label = tr(R.string.onb_grams_label),
                    onSelect = { grams ->
                        onUpdateSettings { it.copy(gramsPerDose = grams) }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${formatGrams(settings.gramsPerDose, isEnglish)} g / ${tr(R.string.unit_dose_singular)} · ${formatGrams(settings.dailyGramsTarget, isEnglish)} g/d",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(gramsPerDose = (it.gramsPerDose - 0.5).coerceAtLeast(0.5))
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "-0.5 g", modifier = Modifier.size(18.dp))
                        }
                        FilledTonalIconButton(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(gramsPerDose = (it.gramsPerDose + 0.5).coerceAtMost(50.0))
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "+0.5 g", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (settings.dosePhase == DosePhase.LOADING) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CustomizableIntChipRow(
                        label = tr(R.string.settings_loading_duration),
                        presets = listOf(5, 6, 7),
                        selectedValue = settings.loadingDurationDays,
                        minValue = 2,
                        maxValue = 30,
                        dialogTitle = tr(R.string.custom_dialog_loading_days_title),
                        suffix = tr(R.string.unit_day_plural),
                        labelFormatter = { locCtx.getString(R.string.settings_days_chip, it) },
                        onSelect = { value ->
                            onUpdateSettings {
                                it.copy(
                                    loadingDurationDays = value,
                                    loadingStartDateIso = it.loadingStartDateIso ?: today.toString()
                                )
                            }
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(R.string.settings_auto_switch_title),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = tr(R.string.settings_auto_switch_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSwitchToMaintenance,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(autoSwitchToMaintenance = checked) }
                            }
                        )
                    }

                    if (settings.customReminderTimes.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = tr(R.string.custom_override_hint, settings.effectiveDosesPerDay),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    } else {
                        CustomizableIntChipRow(
                            label = tr(R.string.settings_doses_per_day),
                            presets = listOf(2, 3, 4),
                            selectedValue = settings.effectiveDosesPerDay,
                            minValue = 2,
                            maxValue = 8,
                            dialogTitle = tr(R.string.custom_dialog_doses_title),
                            labelFormatter = { "$it" },
                            onSelect = { value ->
                                onUpdateSettings { it.copy(dosesPerDay = value) }
                            }
                        )
                        CustomizableIntChipRow(
                            label = tr(R.string.settings_interval_between),
                            presets = listOf(3, 4, 5, 6),
                            selectedValue = settings.loadingIntervalHours,
                            minValue = 1,
                            maxValue = 12,
                            dialogTitle = tr(R.string.custom_dialog_interval_title),
                            suffix = "h",
                            labelFormatter = { "${it}h" },
                            onSelect = { value ->
                                onUpdateSettings { it.copy(loadingIntervalHours = value) }
                            }
                        )
                    }

                    val previewSlots = ReminderTimeCalculator.scheduledTimesForDate(
                        settings = settings.copy(activeDays = setOf(today.dayOfWeek.value)),
                        date = today
                    )
                    if (previewSlots.isNotEmpty()) {
                        val previewText = previewSlots.joinToString(" · ") {
                            DateFormatting.formatHourMinute(it.hour, it.minute)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = tr(
                                    R.string.settings_schedule_preview,
                                    previewText,
                                    formatGrams(settings.dailyGramsTarget, isEnglish)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Collapsible 1: Follow-ups, quiet hours & pause (all customizable)
        item {
            ExpandableSectionCard(
                title = tr(R.string.settings_exp_smart_title),
                summary = smartOptionsSummary,
                icon = Icons.Rounded.Bedtime,
                expanded = expandSmartOptions,
                onToggle = { expandSmartOptions = !expandSmartOptions }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(R.string.settings_nag_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(R.string.settings_nag_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.smartNagEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(smartNagEnabled = checked) }
                        }
                    )
                }

                if (settings.smartNagEnabled) {
                    CustomizableIntChipRow(
                        label = tr(R.string.settings_repeat_every),
                        presets = listOf(15, 30, 45, 60),
                        selectedValue = settings.smartNagIntervalMinutes,
                        minValue = 5,
                        maxValue = 240,
                        dialogTitle = tr(R.string.custom_dialog_nag_interval_title),
                        suffix = "min",
                        labelFormatter = { "${it}m" },
                        onSelect = { value ->
                            onUpdateSettings { it.copy(smartNagIntervalMinutes = value) }
                        }
                    )
                    CustomizableIntChipRow(
                        label = tr(R.string.settings_max_followups),
                        presets = listOf(2, 4, 6, 8),
                        selectedValue = settings.smartNagMaxCount,
                        minValue = 1,
                        maxValue = 24,
                        dialogTitle = tr(R.string.custom_dialog_nag_max_title),
                        labelFormatter = { "$it" },
                        onSelect = { value ->
                            onUpdateSettings { it.copy(smartNagMaxCount = value) }
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(R.string.settings_quiet_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(R.string.settings_quiet_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(quietHoursEnabled = checked) }
                        }
                    )
                }

                if (settings.quietHoursEnabled) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showQuietTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(R.string.settings_quiet_from),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = quietTimeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                CustomizableIntChipRow(
                    label = tr(R.string.settings_snooze_label),
                    presets = listOf(10, 15, 30, 60),
                    selectedValue = settings.snoozeMinutes,
                    minValue = 1,
                    maxValue = 180,
                    dialogTitle = tr(R.string.custom_dialog_snooze_title),
                    suffix = "min",
                    labelFormatter = { "${it}m" },
                    onSelect = { value ->
                        onUpdateSettings { it.copy(snoozeMinutes = value) }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PauseCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(R.string.settings_pause_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (isPausedToday) {
                        val untilText = settings.pauseUntilDateIso
                            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            ?.let { DateFormatting.formatDayMonth(it, isEnglish) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (untilText != null) {
                                        tr(R.string.settings_pause_until_label, untilText)
                                    } else {
                                        tr(R.string.settings_pause_today_label)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Button(
                                    onClick = onResumeReminders,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(tr(R.string.action_resume))
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 7, 14).forEach { days ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onPauseReminders(days) },
                                    label = { Text(tr(R.string.settings_days_chip, days)) }
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showCustomPauseDialog = true },
                                label = { Text(tr(R.string.custom_other_chip)) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Collapsible 2: Alert style & custom phrases
        item {
            ExpandableSectionCard(
                title = tr(R.string.settings_exp_style_title),
                summary = styleAndPhrasesSummary,
                icon = Icons.Rounded.Tune,
                expanded = expandStyleAndPhrases,
                onToggle = { expandStyleAndPhrases = !expandStyleAndPhrases }
            ) {
                NotificationStyle.entries.forEach { style ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings { it.copy(notificationStyle = style) }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.notificationStyle == style,
                            onClick = { onUpdateSettings { it.copy(notificationStyle = style) } }
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(
                                text = tr(style.labelRes()),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = tr(style.descriptionRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(R.string.settings_custom_phrases_title, settings.customPhrases.size),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newPhraseInput,
                            onValueChange = { newPhraseInput = it.take(120) },
                            label = { Text(tr(R.string.settings_add_phrase_hint)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                if (newPhraseInput.isNotBlank()) {
                                    onAddCustomPhrase(newPhraseInput)
                                    newPhraseInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = tr(R.string.settings_add_phrase_cd))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val list = ReminderMessages.allFunnyFor(isEnglish)
                                newPhraseInput = list[Random.nextInt(list.size)].take(120)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr(R.string.settings_give_idea))
                        }
                    }

                    settings.customPhrases.forEach { phrase ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "«$phrase»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveCustomPhrase(phrase) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = tr(R.string.settings_delete_phrase_cd),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (settings.mutedBuiltinPhrases.isNotEmpty()) {
                        TextButton(onClick = onRestoreMutedPhrases) {
                            Text(tr(R.string.settings_restore_muted, settings.mutedBuiltinPhrases.size))
                        }
                    }
                }
            }
        }

        // Collapsible 3: Language, theme, stock & backup
        item {
            ExpandableSectionCard(
                title = tr(R.string.settings_exp_stock_lang_title),
                summary = stockSummary,
                icon = Icons.Rounded.Inventory2,
                expanded = expandStockAndBackup,
                onToggle = { expandStockAndBackup = !expandStockAndBackup }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr(R.string.settings_language_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { language ->
                            FilterChip(
                                selected = settings.appLanguage == language,
                                onClick = {
                                    onUpdateSettings { it.copy(appLanguage = language) }
                                },
                                label = { Text(tr(language.labelRes())) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr(R.string.settings_theme_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    onUpdateSettings { it.copy(themeMode = mode) }
                                },
                                label = { Text(tr(mode.labelRes())) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(R.string.settings_stock_toggle_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(R.string.settings_stock_toggle_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.stockEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(stockEnabled = checked) }
                        }
                    )
                }

                if (settings.stockEnabled) {
                    CustomizableGramsChipRow(
                        label = tr(R.string.settings_container_size),
                        presets = listOf(300.0, 500.0, 1000.0),
                        selectedValue = settings.containerTotalGrams,
                        minValue = 10.0,
                        maxValue = 20000.0,
                        dialogTitle = tr(R.string.custom_dialog_tub_title),
                        onSelect = { newTotal ->
                            onUpdateSettings { current ->
                                current.copy(
                                    containerTotalGrams = newTotal,
                                    stockRemainingGrams = current.stockRemainingGrams.coerceAtMost(newTotal)
                                )
                            }
                        }
                    )
                    CustomizableGramsChipRow(
                        label = tr(R.string.settings_low_stock_at),
                        presets = listOf(30.0, 50.0, 100.0),
                        selectedValue = settings.lowStockThresholdGrams,
                        minValue = 1.0,
                        maxValue = 5000.0,
                        dialogTitle = tr(R.string.custom_dialog_threshold_title),
                        onSelect = { value ->
                            onUpdateSettings { it.copy(lowStockThresholdGrams = value) }
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = tr(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportJson,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON")
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV")
                    }
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr(R.string.settings_import_json))
                }
                TextButton(
                    onClick = onRestartOnboarding,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(R.string.settings_restart_onboarding))
                }
            }
        }
    }

    // Edit existing reminder time
    val idx = editingTimeIndex
    if (idx != null) {
        val current = displayedReminderTimes.getOrNull(idx) ?: LocalTime.of(settings.reminderHour, settings.reminderMinute)
        val timePickerState = rememberTimePickerState(
            initialHour = current.hour,
            initialMinute = current.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { editingTimeIndex = null },
            title = { Text(tr(R.string.dialog_reminder_time_title)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReminderTime(idx, timePickerState.hour, timePickerState.minute)
                        editingTimeIndex = null
                    }
                ) {
                    Text(tr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeIndex = null }) { Text(tr(R.string.action_cancel)) }
            }
        )
    }

    // Add another reminder time
    if (showAddTimePicker) {
        val suggestedHour = ((displayedReminderTimes.lastOrNull()?.hour ?: 9) + 4) % 24
        val addState = rememberTimePickerState(
            initialHour = suggestedHour,
            initialMinute = 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showAddTimePicker = false },
            title = { Text(tr(R.string.custom_add_time)) },
            text = { TimePicker(state = addState) },
            confirmButton = {
                Button(
                    onClick = {
                        onAddReminderTime(addState.hour, addState.minute)
                        showAddTimePicker = false
                    }
                ) {
                    Text(tr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTimePicker = false }) { Text(tr(R.string.action_cancel)) }
            }
        )
    }

    if (showQuietTimePicker) {
        val quietState = rememberTimePickerState(
            initialHour = settings.quietStartHour,
            initialMinute = settings.quietStartMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showQuietTimePicker = false },
            title = { Text(tr(R.string.dialog_quiet_time_title)) },
            text = { TimePicker(state = quietState) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                quietStartHour = quietState.hour,
                                quietStartMinute = quietState.minute
                            )
                        }
                        showQuietTimePicker = false
                    }
                ) {
                    Text(tr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuietTimePicker = false }) { Text(tr(R.string.action_cancel)) }
            }
        )
    }

    if (showCustomPauseDialog) {
        CustomNumberInputDialog(
            title = tr(R.string.custom_dialog_pause_title),
            initialValue = 5.0,
            minValue = 1.0,
            maxValue = 90.0,
            allowDecimal = false,
            suffix = tr(R.string.unit_day_plural),
            onDismiss = { showCustomPauseDialog = false },
            onConfirm = { value ->
                onPauseReminders(value.toInt().coerceIn(1, 90))
                showCustomPauseDialog = false
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun ExpandableSectionCard(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = tr(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    content()
                }
            }
        }
    }
}
