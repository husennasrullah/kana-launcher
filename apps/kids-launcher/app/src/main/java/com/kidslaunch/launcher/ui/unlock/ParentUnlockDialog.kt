package com.kidslaunch.launcher.ui.unlock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidslaunch.launcher.ui.components.PinDots
import com.kidslaunch.launcher.ui.components.PinNumpad
import com.kidslaunch.launcher.ui.theme.KidsColors

/** Overlay PIN orang tua: numpad 6 digit, shake bila salah, lockout 1 menit setelah 3x salah. */
@Composable
fun ParentUnlockDialog(
    state: ParentUnlockUiState,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    onUnlocked: () -> Unit,
) {
    LaunchedEffect(state.unlocked) {
        if (state.unlocked) onUnlocked()
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(dismissOnClickOutside = false),
    ) {
        Column(
            modifier = Modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(KidsColors.TileBg)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Khusus Orang Tua", style = MaterialTheme.typography.titleLarge, color = KidsColors.TextPrimary)
            Text("Masukkan PIN 6 digit", style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
            PinDots(filled = state.input.length, shakeTrigger = state.shakeTrigger)
            Text(
                text = state.message.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            PinNumpad(
                onDigit = onDigit,
                onDelete = onDelete,
                onCancel = onCancel,
                enabled = !state.isLockedOut,
            )
        }
    }
}
