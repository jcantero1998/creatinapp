package com.creatineapp.android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.creatineapp.android.R
import com.creatineapp.android.domain.model.formatGrams
import com.creatineapp.android.ui.LocalIsEnglish
import com.creatineapp.android.ui.tr

@Composable
fun CustomNumberInputDialog(
    title: String,
    initialValue: Double,
    minValue: Double,
    maxValue: Double,
    allowDecimal: Boolean,
    suffix: String = "",
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    val initialText = if (allowDecimal) {
        formatGrams(initialValue, isEnglish = true)
    } else {
        initialValue.toInt().toString()
    }
    var inputText by remember { mutableStateOf(initialText) }

    val parsed = inputText.replace(',', '.').toDoubleOrNull()
    val isValid = parsed != null && parsed in minValue..maxValue &&
        (allowDecimal || parsed % 1.0 == 0.0)

    val minStr = if (allowDecimal) formatGrams(minValue, isEnglish) else minValue.toInt().toString()
    val maxStr = if (allowDecimal) formatGrams(maxValue, isEnglish) else maxValue.toInt().toString()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { ch ->
                            ch.isDigit() || (allowDecimal && (ch == '.' || ch == ','))
                        }
                        inputText = filtered.take(8)
                    },
                    singleLine = true,
                    suffix = if (suffix.isNotEmpty()) {
                        { Text(suffix) }
                    } else null,
                    isError = inputText.isNotEmpty() && !isValid,
                    supportingText = { Text(tr(R.string.custom_range_hint, minStr, maxStr)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = {
                    val value = parsed ?: return@Button
                    onConfirm(value)
                }
            ) {
                Text(tr(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun CustomizableIntChipRow(
    label: String,
    presets: List<Int>,
    selectedValue: Int,
    minValue: Int,
    maxValue: Int,
    dialogTitle: String,
    suffix: String = "",
    labelFormatter: (Int) -> String,
    onSelect: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val isCustom = selectedValue !in presets

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { option ->
                FilterChip(
                    selected = selectedValue == option,
                    onClick = { onSelect(option) },
                    label = { Text(labelFormatter(option)) }
                )
            }
            FilterChip(
                selected = isCustom,
                onClick = { showDialog = true },
                label = {
                    Text(
                        if (isCustom) labelFormatter(selectedValue) else tr(R.string.custom_other_chip)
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

    if (showDialog) {
        CustomNumberInputDialog(
            title = dialogTitle,
            initialValue = selectedValue.toDouble(),
            minValue = minValue.toDouble(),
            maxValue = maxValue.toDouble(),
            allowDecimal = false,
            suffix = suffix,
            onDismiss = { showDialog = false },
            onConfirm = { value ->
                onSelect(value.toInt().coerceIn(minValue, maxValue))
                showDialog = false
            }
        )
    }
}

@Composable
fun CustomizableGramsChipRow(
    presets: List<Double>,
    selectedValue: Double,
    minValue: Double,
    maxValue: Double,
    dialogTitle: String,
    label: String? = null,
    onSelect: (Double) -> Unit
) {
    val isEnglish = LocalIsEnglish.current
    var showDialog by remember { mutableStateOf(false) }
    val isCustom = presets.none { kotlin.math.abs(it - selectedValue) < 0.001 }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = kotlin.math.abs(selectedValue - preset) < 0.001,
                    onClick = { onSelect(preset) },
                    label = { Text("${formatGrams(preset, isEnglish)} g") }
                )
            }
            FilterChip(
                selected = isCustom,
                onClick = { showDialog = true },
                label = {
                    Text(
                        if (isCustom) "${formatGrams(selectedValue, isEnglish)} g"
                        else tr(R.string.custom_other_chip)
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

    if (showDialog) {
        CustomNumberInputDialog(
            title = dialogTitle,
            initialValue = selectedValue,
            minValue = minValue,
            maxValue = maxValue,
            allowDecimal = true,
            suffix = "g",
            onDismiss = { showDialog = false },
            onConfirm = { value ->
                onSelect(value.coerceIn(minValue, maxValue))
                showDialog = false
            }
        )
    }
}
