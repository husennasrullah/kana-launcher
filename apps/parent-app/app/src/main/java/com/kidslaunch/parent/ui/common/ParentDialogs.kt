package com.kidslaunch.parent.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidslaunch.parent.ui.theme.ParentColors

/**
 * Dialog bergaya Kana: kartu putih membulat dengan judul, isi yang bisa digulir, dan tombol sama lebar.
 * Pasangan [DialogButton] untuk [confirmButton] dan [dismissButton].
 */
@Composable
fun ParentAlertDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ParentSurface(Modifier.padding(horizontal = 24.dp).widthIn(max = 480.dp).fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (title != null) {
                    ProvideDialogText(MaterialTheme.typography.titleLarge, ParentColors.Ink, Modifier.semantics { heading() }, title)
                }
                if (text != null) {
                    Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        ProvideDialogText(MaterialTheme.typography.bodyMedium, ParentColors.TextMuted, Modifier, text)
                    }
                }
                if (confirmButton != null || dismissButton != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (dismissButton != null) Box(Modifier.weight(1f)) { dismissButton() }
                        if (confirmButton != null) Box(Modifier.weight(1f)) { confirmButton() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProvideDialogText(
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides color,
        androidx.compose.material3.LocalTextStyle provides style,
    ) { Box(modifier) { content() } }
}

/** Tombol dialog selebar kolomnya. Dismiss memakai nada terang, konfirmasi memakai oranye atau merah. */
@Composable
fun DialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: ButtonTone = ButtonTone.Primary,
) {
    ParentButton(onClick, modifier.fillMaxWidth(), enabled, tone, compact = true) { Text(text) }
}
