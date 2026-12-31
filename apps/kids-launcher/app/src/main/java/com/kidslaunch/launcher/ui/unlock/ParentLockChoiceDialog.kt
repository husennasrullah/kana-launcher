package com.kidslaunch.launcher.ui.unlock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kidslaunch.launcher.ui.components.KidsButton
import com.kidslaunch.launcher.ui.theme.KidsColors

/** Setelah PIN benar saat HP dikunci jarak jauh: buka kunci di HP ini, atau lanjut ke pengaturan launcher. */
@Composable
fun ParentLockChoiceDialog(onUnlock: () -> Unit, onSettings: () -> Unit, onCancel: () -> Unit) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(KidsColors.TileBg)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("HP sedang dikunci", style = MaterialTheme.typography.titleLarge, color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
            Text("Dikunci dari HP orang tua.", style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted, textAlign = TextAlign.Center)
            KidsButton(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) {
                Text("Buka kunci", style = MaterialTheme.typography.labelLarge)
            }
            KidsButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Pengaturan launcher", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onClick = onCancel) { Text("Batal", color = KidsColors.TextMuted) }
        }
    }
}
