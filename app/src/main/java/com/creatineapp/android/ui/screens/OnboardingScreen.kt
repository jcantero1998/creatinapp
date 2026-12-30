package com.creatineapp.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.creatineapp.android.R
import com.creatineapp.android.domain.DateFormatting
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.ReminderMessages
import com.creatineapp.android.domain.model.ReminderTone
import com.creatineapp.android.ui.LocalIsEnglish
import com.creatineapp.android.ui.LocalLocalizedContext
import com.creatineapp.android.ui.components.CustomizableGramsChipRow
import com.creatineapp.android.ui.components.CustomizableIntChipRow
import com.creatineapp.android.ui.labelRes
import com.creatineapp.android.ui.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onComplete: (
        phase: DosePhase,
        gramsPerDose: Double,
        loadingDays: Int,
        containerGrams: Double,
        hour: Int,
        minute: Int,
        smartNag: Boolean,
        quietHour: Int,
        tone: ReminderTone
    ) -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    val locCtx = LocalLocalizedContext.current
    var step by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(DosePhase.MAINTENANCE) }
    var gramsPerDose by remember { mutableStateOf(5.0) }
    var loadingDays by remember { mutableIntStateOf(5) }
    var containerGrams by remember { mutableStateOf(300.0) }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }
    var smartNag by remember { mutableStateOf(true) }
    var quietHour by remember { mutableIntStateOf(22) }
    var tone by remember { mutableStateOf(ReminderTone.RANDOM_FUNNY) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showQuietTimePicker by remember { mutableStateOf(false) }

    val finish: () -> Unit = {
        onComplete(
            phase,
            gramsPerDose,
            loadingDays,
            containerGrams,
            hour,
            minute,
            smartNag,
            quietHour,
            tone
        )
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { index ->
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (index == step) 32.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index <= step) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val nextLang = if (isEnglish) AppLanguage.SPANISH else AppLanguage.ENGLISH
                        FilterChip(
                            selected = selectedLanguage != AppLanguage.SYSTEM,
                            onClick = { onSelectLanguage(nextLang) },
                            label = { Text("ES / EN", fontWeight = FontWeight.SemiBold) }
                        )
                        TextButton(onClick = finish) {
                            Text(tr(R.string.action_skip))
                        }
                    }
                }

                when (step) {
                    0 -> {
                        OnboardingHeader(
                            icon = Icons.Rounded.Bolt,
                            title = tr(R.string.onb_step1_title),
                            subtitle = tr(R.string.onb_step1_subtitle)
                        )

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(tr(R.string.onb_phase_question), style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DosePhase.entries.forEach { option ->
                                        FilterChip(
                                            selected = phase == option,
                                            onClick = { phase = option },
                                            label = { Text(tr(option.labelRes())) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                if (phase == DosePhase.LOADING) {
                                    CustomizableIntChipRow(
                                        label = tr(R.string.onb_loading_hint),
                                        presets = listOf(5, 6, 7),
                                        selectedValue = loadingDays,
                                        minValue = 2,
                                        maxValue = 30,
                                        dialogTitle = tr(R.string.custom_dialog_loading_days_title),
                                        suffix = tr(R.string.unit_day_plural),
                                        labelFormatter = { locCtx.getString(R.string.settings_days_chip, it) },
                                        onSelect = { loadingDays = it }
                                    )
                                }

                                CustomizableGramsChipRow(
                                    label = tr(R.string.onb_grams_label),
                                    presets = listOf(3.0, 5.0, 10.0),
                                    selectedValue = gramsPerDose,
                                    minValue = 0.5,
                                    maxValue = 50.0,
                                    dialogTitle = tr(R.string.custom_dialog_grams_title),
                                    onSelect = { gramsPerDose = it }
                                )

                                CustomizableGramsChipRow(
                                    label = tr(R.string.onb_tub_size_label),
                                    presets = listOf(300.0, 500.0, 1000.0),
                                    selectedValue = containerGrams,
                                    minValue = 10.0,
                                    maxValue = 20000.0,
                                    dialogTitle = tr(R.string.custom_dialog_tub_title),
                                    onSelect = { containerGrams = it }
                                )
                            }
                        }
                    }

                    1 -> {
                        OnboardingHeader(
                            icon = Icons.Rounded.Schedule,
                            title = tr(R.string.onb_step2_title),
                            subtitle = tr(R.string.onb_step2_subtitle)
                        )

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(tr(R.string.dialog_reminder_time_title), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = DateFormatting.formatHourMinute(hour, minute),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(8, 9, 14, 18, 21).forEach { preset ->
                                        FilterChip(
                                            selected = hour == preset && minute == 0,
                                            onClick = {
                                                hour = preset
                                                minute = 0
                                            },
                                            label = { Text(DateFormatting.formatHourMinute(preset, 0)) }
                                        )
                                    }
                                }
                                OutlinedButton(onClick = { showTimePicker = true }) {
                                    Text(tr(R.string.onb_pick_other_time))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr(R.string.settings_nag_title), style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            tr(R.string.onb_nag_sub),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = smartNag, onCheckedChange = { smartNag = it })
                                }

                                Text(tr(R.string.onb_quiet_from), style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val qPresets = listOf(21, 22, 23)
                                    qPresets.forEach { qHour ->
                                        FilterChip(
                                            selected = quietHour == qHour,
                                            onClick = { quietHour = qHour },
                                            label = { Text("${qHour}:00") }
                                        )
                                    }
                                    val isCustomQuiet = quietHour !in qPresets
                                    FilterChip(
                                        selected = isCustomQuiet,
                                        onClick = { showQuietTimePicker = true },
                                        label = {
                                            Text(
                                                if (isCustomQuiet) DateFormatting.formatHourMinute(quietHour, 0)
                                                else tr(R.string.onb_pick_quiet_time)
                                            )
                                        },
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

                    else -> {
                        OnboardingHeader(
                            icon = Icons.Rounded.NotificationsActive,
                            title = tr(R.string.onb_step3_title),
                            subtitle = tr(R.string.onb_step3_subtitle)
                        )

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReminderTone.entries.filter { it != ReminderTone.CUSTOM }.forEach { option ->
                                        FilterChip(
                                            selected = tone == option,
                                            onClick = { tone = option },
                                            label = { Text(tr(option.labelRes())) }
                                        )
                                    }
                                }

                                val pool = remember(tone, isEnglish) { ReminderMessages.poolFor(tone, isEnglish) }
                                var previewIdx by remember(tone, isEnglish) { mutableIntStateOf(0) }
                                val phrase = pool.getOrElse(previewIdx % pool.size.coerceAtLeast(1)) { "" }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "«$phrase»",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    if (pool.isNotEmpty()) previewIdx = (previewIdx + 1) % pool.size
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(tr(R.string.settings_another_phrase))
                                            }
                                        }
                                    }
                                }

                                if (hasNotificationPermission) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                tr(R.string.onb_notif_granted),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onRequestNotificationPermission,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(tr(R.string.onb_notif_enable))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(tr(R.string.action_back))
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step++ else finish()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = tr(if (step < 2) R.string.action_next else R.string.action_start),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(tr(R.string.dialog_reminder_time_title)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(
                    onClick = {
                        hour = state.hour
                        minute = state.minute
                        showTimePicker = false
                    }
                ) {
                    Text(tr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(tr(R.string.action_cancel)) }
            }
        )
    }

    if (showQuietTimePicker) {
        val qState = rememberTimePickerState(
            initialHour = quietHour,
            initialMinute = 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showQuietTimePicker = false },
            title = { Text(tr(R.string.dialog_quiet_time_title)) },
            text = { TimePicker(state = qState) },
            confirmButton = {
                Button(
                    onClick = {
                        quietHour = qState.hour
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
}

@Composable
private fun OnboardingHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
