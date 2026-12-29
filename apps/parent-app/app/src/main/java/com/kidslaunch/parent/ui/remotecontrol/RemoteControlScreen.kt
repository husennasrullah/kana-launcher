package com.kidslaunch.parent.ui.remotecontrol

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.domain.commandLabel
import com.kidslaunch.parent.domain.statusLabel
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType

const val COMMAND_POLL_MS = 5_000L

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

    ParentScaffold(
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
                val busy = state.sending != null
                val unlock = ImageVector.vectorResource(R.drawable.ic_lock_open)
                val time = ImageVector.vectorResource(R.drawable.ic_time_plus)
                HeroCard {
                    Text("Layar HP anak", style = MaterialTheme.typography.headlineSmall)
                    Text("Kunci saat waktunya istirahat. Buka kembali saat anak boleh bermain.",
                        style = MaterialTheme.typography.bodyMedium, color = ParentColors.OnNightMuted)
                    ActionPair(
                        first = {
                            ScreenButton("Kunci HP", Icons.Default.Lock, it, ButtonTone.Primary,
                                !busy, state.sending == CommandType.LOCK_NOW) { confirmLock = true }
                        },
                        second = {
                            ScreenButton("Buka kunci", unlock, it, ButtonTone.Light,
                                !busy, state.sending == CommandType.UNLOCK, onUnlock)
                        },
                    )
                }
                ActionPair(
                    first = {
                        ActionCard("Kirim pesan", Icons.Default.Email, ParentColors.Sky, it,
                            !busy, state.sending == CommandType.SEND_MESSAGE) { showMessage = true }
                    },
                    second = {
                        ActionCard("Tambah waktu", time, ParentColors.Peach, it,
                            !busy, state.sending == CommandType.EXTEND_TIME) { showExtend = true }
                    },
                )
                SectionLabel("Riwayat perintah", Modifier.padding(top = 12.dp))
                ParentCard {
                    if (state.history.isEmpty()) {
                        Text("Belum ada perintah.", color = ParentColors.TextMuted)
                    }
                    state.history.take(10).forEachIndexed { index, cmd ->
                        if (index > 0) HorizontalDivider(color = ParentColors.Soft)
                        val icon = when (cmd.commandType) {
                            CommandType.LOCK_NOW -> Icons.Default.Lock
                            CommandType.UNLOCK -> unlock
                            CommandType.EXTEND_TIME -> time
                            CommandType.SEND_MESSAGE -> Icons.Default.Email
                            CommandType.BLOCK_APP -> ImageVector.vectorResource(R.drawable.ic_app_grid)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconBadge(icon, Modifier.size(38.dp), container = ParentColors.Paper)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(commandLabel(cmd), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium)
                                val color = when (cmd.status) {
                                    CommandStatus.EXECUTED -> ParentColors.Green
                                    CommandStatus.FAILED -> ParentColors.Red
                                    CommandStatus.PENDING, CommandStatus.DELIVERED -> ParentColors.Yellow
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(7.dp).background(color, CircleShape))
                                    Text(statusLabel(cmd.status), style = MaterialTheme.typography.bodySmall,
                                        color = ParentColors.TextMuted)
                                }
                            }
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
private fun ScreenButton(
    title: String,
    icon: ImageVector,
    modifier: Modifier,
    tone: ButtonTone,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    ParentButton(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, tone = tone, compact = true) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = tone.content, strokeWidth = 2.dp)
        else Icon(icon, null, Modifier.size(18.dp))
        Text(title)
    }
}

@Composable
private fun Paywall(modifier: Modifier, onUpgrade: () -> Unit) {
    UpgradePanel("Pendampingan tanpa jarak", "Kontrol jarak jauh tersedia untuk keluarga dengan paket Premium dan Family.", onUpgrade, modifier)
}
