package com.kidslaunch.parent.ui.settings

import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.BuildConfig
import com.kidslaunch.parent.domain.AuthValidation
import com.kidslaunch.parent.domain.tierLabel
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors

private enum class Dialog { None, Name, Password, Logout, Delete }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onRename: (name: String, onDone: () -> Unit) -> Unit,
    onChangePassword: (current: String, new: String, onDone: () -> Unit) -> Unit,
    onDeleteAccount: (password: String, onDone: () -> Unit) -> Unit,
    onOpenSubscription: () -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit,
    onOpenFamily: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf(Dialog.None) }

    LaunchedEffect(state.message, state.error, dialog) {
        // Error saat dialog terbuka ditampilkan di dalam dialog, bukan snackbar
        val text = state.message ?: state.error.takeIf { dialog == Dialog.None && state.profile != null }
        text?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }

    ParentScaffold(
        topBar = { ParentTopBar("Akun saya") },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val profile = state.profile
        when {
            state.loading -> FullScreenLoading(Modifier.padding(padding))
            profile == null -> ErrorState(state.error ?: "Gagal memuat profil", onRetry, Modifier.padding(padding))
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroCard {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        InitialBadge(profile.name, Modifier.size(52.dp), container = ParentColors.Accent, content = ParentColors.Night)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(profile.name, style = MaterialTheme.typography.titleLarge, color = ParentColors.Cream)
                            Text(profile.email, color = ParentColors.OnNightMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    ParentButton(onClick = { dialog = Dialog.Name }, enabled = !state.busy, tone = ButtonTone.Light, compact = true) { Text("Ubah profil") }
                }
                SectionLabel("Akun & Keamanan", Modifier.padding(top = 8.dp))
                FeatureRow(Icons.Default.Star, "Paket ${tierLabel(profile.subscriptionTier)}", "Lihat manfaat dan kelola langganan", onOpenSubscription, container = ParentColors.Butter)
                FeatureRow(Icons.Default.Face, "Akses keluarga", "Undang pasangan atau pengasuh ikut memantau", onOpenFamily, container = ParentColors.Mint)
                FeatureRow(Icons.Default.Lock, "Ganti password", "Jaga keamanan akun keluarga", { if (!state.busy) dialog = Dialog.Password }, container = ParentColors.Sky)
                ParentButton(onClick = { dialog = Dialog.Logout }, enabled = !state.busy, tone = ButtonTone.Danger,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(20.dp))
                    Text("Keluar dari akun")
                }
                TextButton(onClick = { dialog = Dialog.Delete }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Hapus akun dan data", color = ParentColors.Red, style = MaterialTheme.typography.labelLarge)
                }
                Text(
                    "Kana Parent v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParentColors.TextMuted,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    when (dialog) {
        Dialog.None -> Unit
        Dialog.Name -> NameDialog(
            initial = state.profile?.name.orEmpty(),
            busy = state.busy,
            error = state.error,
            onDismiss = { dialog = Dialog.None },
            onSave = { onRename(it) { dialog = Dialog.None } },
        )
        Dialog.Password -> PasswordDialog(
            busy = state.busy,
            error = state.error,
            onDismiss = { dialog = Dialog.None },
            onSave = { cur, new -> onChangePassword(cur, new) { dialog = Dialog.None } },
        )
        Dialog.Delete -> DeleteAccountDialog(
            busy = state.busy,
            error = state.error,
            onDismiss = { dialog = Dialog.None },
            onDelete = { onDeleteAccount(it) { dialog = Dialog.None } },
        )
        Dialog.Logout -> ParentAlertDialog(
            onDismissRequest = { dialog = Dialog.None },
            title = { Text("Keluar dari akun?") },
            text = { Text("Kamu perlu login lagi untuk memantau anak. Pengaturan di HP anak tidak berubah.") },
            confirmButton = {
                DialogButton("Keluar", {
                    dialog = Dialog.None
                    onLogout()
                }, tone = ButtonTone.Danger)
            },
            dismissButton = { DialogButton("Batal", { dialog = Dialog.None }, tone = ButtonTone.Light) },
        )
    }
}

@Composable
private fun NameDialog(initial: String, busy: Boolean, error: String?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val err = AuthValidation.nameError(name)
    ParentAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Ubah nama") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                isError = err != null || error != null,
                supportingText = { (err ?: error)?.let { Text(it) } },
            )
        },
        confirmButton = { DialogButton(if (busy) "Menyimpan…" else "Simpan", { onSave(name) }, enabled = err == null && !busy) },
        dismissButton = { DialogButton("Batal", onDismiss, enabled = !busy, tone = ButtonTone.Light) },
    )
}

@Composable
private fun PasswordDialog(busy: Boolean, error: String?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val errors = validatePasswordChange(current, new, confirm)

    @Composable
    fun field(value: String, onChange: (String) -> Unit, label: String, err: String?) = OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = !busy,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isError = submitted && err != null,
        supportingText = { if (submitted && err != null) Text(err) },
    )

    ParentAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Ganti password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                field(current, { current = it }, "Password lama", errors.current)
                field(new, { new = it }, "Password baru (min. 8 karakter)", errors.new)
                field(confirm, { confirm = it }, "Konfirmasi password baru", errors.confirm)
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            DialogButton(if (busy) "Menyimpan…" else "Simpan", {
                submitted = true
                if (errors.valid) onSave(current, new)
            }, enabled = !busy)
        },
        dismissButton = { DialogButton("Batal", onDismiss, enabled = !busy, tone = ButtonTone.Light) },
    )
}

@Composable
private fun DeleteAccountDialog(busy: Boolean, error: String?, onDismiss: () -> Unit, onDelete: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    ParentAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Hapus akun permanen?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Profil, semua HP anak, daftar aplikasi, jadwal, riwayat, dan sisa langganan akan dihapus dan tidak bisa dikembalikan.")
                Text("Perlindungan di HP anak ikut lepas begitu HP itu terhubung ke internet.")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                )
            }
        },
        confirmButton = {
            DialogButton(if (busy) "Menghapus…" else "Hapus permanen", { onDelete(password) },
                enabled = !busy && password.isNotEmpty(), tone = ButtonTone.Danger)
        },
        dismissButton = { DialogButton("Batal", onDismiss, enabled = !busy, tone = ButtonTone.Light) },
    )
}
