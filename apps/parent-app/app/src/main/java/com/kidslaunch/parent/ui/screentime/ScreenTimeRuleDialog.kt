package com.kidslaunch.parent.ui.screentime

import com.kidslaunch.parent.ui.common.ParentOutlinedButton as OutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.domain.formatHHmm
import com.kidslaunch.parent.domain.parseHHmm
import com.kidslaunch.parent.domain.rangeMinutes
import com.kidslaunch.parent.domain.validateRule
import com.kidslaunch.parent.ui.theme.ParentColors

private enum class PickerTarget { From, Until }

/**
 * Dialog edit aturan satu hari. Rencana awal menyebut "bottom sheet"; dipakai AlertDialog supaya
 * tombol Simpan/Hapus tetap terlihat di atas keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeRuleDialog(
    dayName: String,
    existing: ScreenTimeRuleDto?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (from: String, until: String, limit: Int) -> Unit,
    onDelete: () -> Unit,
) {
    var from by remember { mutableStateOf(existing?.allowedFrom ?: "08:00") }
    var until by remember { mutableStateOf(existing?.allowedUntil ?: "20:00") }
    var limitText by remember { mutableStateOf((existing?.totalDailyLimitMinutes ?: 120).toString()) }
    var picking by remember { mutableStateOf<PickerTarget?>(null) }
    var submitted by remember { mutableStateOf(false) }

    val validation = validateRule(from, until, limitText)
    val range = rangeMinutes(from, until)

    val target = picking
    if (target != null) {
        val (h, m) = parseHHmm(if (target == PickerTarget.From) from else until) ?: (8 to 0)
        val pickerState = rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(if (target == PickerTarget.From) "Boleh mulai pukul" else "Boleh sampai pukul") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val value = formatHHmm(pickerState.hour, pickerState.minute)
                    if (target == PickerTarget.From) from = value else until = value
                    picking = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Batal") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Aturan $dayName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picking = PickerTarget.From }, enabled = !saving) { Text("Mulai $from") }
                    OutlinedButton(onClick = { picking = PickerTarget.Until }, enabled = !saving) { Text("Sampai $until") }
                }
                if (submitted && validation.timeError != null) {
                    Text(validation.timeError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Batas per hari (menit)") },
                    singleLine = true,
                    enabled = !saving,
                    isError = submitted && validation.limitError != null,
                    supportingText = { if (submitted && validation.limitError != null) Text(validation.limitError) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                val limit = validation.limitMinutes
                if (limit != null && range != null && limit > range) {
                    Text(
                        "Batas $limit menit melebihi rentang jam ($range menit), jadi yang berlaku rentang jam.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParentColors.Yellow,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    submitted = true
                    val limit = validation.limitMinutes
                    if (validation.valid && limit != null) onSave(from, until, limit)
                },
            ) { Text(if (saving) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = onDelete, enabled = !saving) { Text("Hapus aturan", color = ParentColors.Red) }
                }
                TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") }
            }
        },
    )
}
