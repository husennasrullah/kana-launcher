package com.kidslaunch.launcher.ui.unlock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidslaunch.launcher.ui.components.KidsButton
import com.kidslaunch.launcher.ui.components.PlayIllustration
import com.kidslaunch.launcher.ui.theme.KidsColors

/** Pesan dari orang tua; muncul meluncur dari atas. [message] dari DataStore (diisi KidsFcmService di Sub-Task 10). */
@Composable
fun ParentMessageDialog(
    message: String,
    onDismiss: () -> Unit,
    senderName: String = "Ayah/Bunda",
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(KidsColors.TileBg)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlayIllustration("BEAR")
                Text("Pesan dari $senderName", style = MaterialTheme.typography.titleLarge, color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
                Text(message, style = MaterialTheme.typography.bodyLarge, color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
                KidsButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Oke", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
