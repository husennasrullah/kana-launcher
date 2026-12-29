package com.kidslaunch.parent.ui.remotecontrol

import com.kidslaunch.parent.ui.common.ButtonTone
import com.kidslaunch.parent.ui.common.DialogButton
import com.kidslaunch.parent.ui.common.ParentAlertDialog
import com.kidslaunch.parent.ui.common.ParentOutlinedButton as OutlinedButton
import com.kidslaunch.parent.ui.common.ParentButton as Button
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.domain.EXTEND_OPTIONS
import com.kidslaunch.parent.domain.MAX_MESSAGE_LENGTH
import com.kidslaunch.parent.domain.messageError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendMessageBottomSheet(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val error = messageError(text)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Kirim pesan ke anak", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Pesan") },
                isError = submitted && error != null,
                supportingText = { Text(if (submitted && error != null) error else "${text.trim().length}/$MAX_MESSAGE_LENGTH") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    submitted = true
                    if (error == null) onSend(text)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Kirim") }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun ExtendTimeDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    ParentAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah waktu layar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EXTEND_OPTIONS.forEach { minutes ->
                    OutlinedButton(onClick = { onPick(minutes) }, modifier = Modifier.fillMaxWidth()) { Text("+$minutes menit") }
                }
            }
        },
        dismissButton = { DialogButton("Batal", onDismiss, tone = ButtonTone.Light) },
    )
}
