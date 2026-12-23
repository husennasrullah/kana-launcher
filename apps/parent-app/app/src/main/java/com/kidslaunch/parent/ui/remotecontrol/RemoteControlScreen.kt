package com.kidslaunch.parent.ui.remotecontrol

import com.kidslaunch.parent.ui.common.ParentTopBar
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.domain.commandLabel
import com.kidslaunch.parent.domain.statusLabel
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType

const val COMMAND_POLL_MS = 5_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteControlScreen(
    state: RemoteControlUiState,
    onBack: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onSendMessage: (String) -> Unit,
    onExtend: (Int) -> Unit,
    onUpgrade: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    var showMessage by remember { mutableStateOf(false) }
    var showExtend by remember { mutableStateOf(false) }
    var confirmLock by remember { mutableStateOf(false) }

    LaunchedEffect(state.info, state.error) {
        (state.info ?: state.error)?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            ParentTopBar("Kontrol jarak jauh", onBack)
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.loading -> FullScreenLoading(Modifier.padding(padding))
            state.locked -> Paywall(Modifier.padding(padding), onUpgrade)
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FamilyBanner("Tetap dekat dari mana saja", "Bantu anak beristirahat, sampaikan pesan, atau beri sedikit waktu tambahan.")
                val busy = state.sending != null
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ControlAction("Kunci HP", "Saatnya beristirahat", Icons.Default.Lock, ParentColors.Rose,
                        state.sending == CommandType.LOCK_NOW, !busy, Modifier.weight(1f)) { confirmLock = true }
                    ControlAction("Buka kunci", "Izinkan bermain lagi", androidx.compose.ui.graphics.vector.ImageVector.vectorResource(com.kidslaunch.parent.R.drawable.ic_lock_open), ParentColors.Mint,
                        state.sending == CommandType.UNLOCK, !busy, Modifier.weight(1f), onUnlock)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ControlAction("Kirim pesan", "Sampaikan perhatian", Icons.Default.Email, ParentColors.Sky,
                        state.sending == CommandType.SEND_MESSAGE, !busy, Modifier.weight(1f)) { showMessage = true }
                    ControlAction("Tambah waktu", "Beri waktu tambahan", Icons.Default.Add, ParentColors.Peach,
                        state.sending == CommandType.EXTEND_TIME, !busy, Modifier.weight(1f)) { showExtend = true }
                }

                SectionLabel("Riwayat perintah", Modifier.padding(top = 12.dp))
                if (state.history.isEmpty()) Text("Belum ada perintah.", color = ParentColors.TextMuted)
                state.history.take(10).forEach { cmd ->
                    ParentCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(commandLabel(cmd), Modifier.weight(1f), maxLines = 2, style = MaterialTheme.typography.titleSmall)
                            val executed = cmd.status == CommandStatus.EXECUTED
                            Pill(statusLabel(cmd.status), container = if (executed) ParentColors.Mint else ParentColors.Butter,
                                content = if (executed) ParentColors.Green else ParentColors.Yellow)
                        }
                    }
                }
            }
        }
    }

    if (showMessage) {
        SendMessageBottomSheet(onDismiss = { showMessage = false }, onSend = {
            showMessage = false
            onSendMessage(it)
        })
    }
    if (showExtend) {
        ExtendTimeDialog(onDismiss = { showExtend = false }, onPick = {
            showExtend = false
            onExtend(it)
        })
    }
    if (confirmLock) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmLock = false },
            title = { Text("Kunci HP anak sekarang?") },
            text = { Text("Layar anak akan terkunci sampai kamu membuka kunci.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmLock = false
                    onLock()
                }) { Text("Kunci", color = ParentColors.Red) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmLock = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun ControlAction(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    tone: androidx.compose.ui.graphics.Color, loading: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    ParentSurface(modifier.heightIn(min = 150.dp), color = tone,
        shape = RoundedCornerShape(24.dp), onClick = onClick, enabled = enabled) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = androidx.compose.ui.graphics.Color.White.copy(alpha = .75f)) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = ParentColors.Ink, strokeWidth = 2.5.dp)
                    else Icon(icon, null, Modifier.size(24.dp), tint = ParentColors.Ink)
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = ParentColors.Ink)
            Text(description, style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }
    }
}

@Composable
private fun Paywall(modifier: Modifier, onUpgrade: () -> Unit) {
    UpgradePanel("Pendampingan tanpa jarak", "Kontrol jarak jauh tersedia untuk keluarga dengan paket Premium dan Family.", onUpgrade, modifier)
}
