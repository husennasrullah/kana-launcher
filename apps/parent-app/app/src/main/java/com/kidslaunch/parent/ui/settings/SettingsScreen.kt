package com.kidslaunch.parent.ui.settings

import com.kidslaunch.shared.brand.BrandOutlinedButton as OutlinedButton
import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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

private enum class Dialog { None, Name, Password, Logout }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onRename: (name: String, onDone: () -> Unit) -> Unit,
    onChangePassword: (current: String, new: String, onDone: () -> Unit) -> Unit,
    onOpenSubscription: () -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit,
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

    Scaffold(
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
                ParentCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InitialBadge(profile.name, Modifier.size(76.dp))
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                        Text(profile.email, color = ParentColors.TextMuted, style = MaterialTheme.typography.bodySmall,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        TextButton(onClick = { dialog = Dialog.Name }, enabled = !state.busy) { Text("Ubah profil") }
                    }
                }
                Text("AKUN & KEAMANAN", style = MaterialTheme.typography.labelSmall, color = ParentColors.TextMuted, modifier = Modifier.padding(top = 12.dp))
                FeatureRow(Icons.Default.Star, "Paket ${tierLabel(profile.subscriptionTier)}", "Lihat manfaat dan kelola langganan", onOpenSubscription)
                FeatureRow(Icons.Default.Lock, "Ganti password", "Jaga keamanan akun keluarga", { if (!state.busy) dialog = Dialog.Password })
                OutlinedButton(onClick = { dialog = Dialog.Logout }, enabled = !state.busy,
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = ParentColors.Red),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("Keluar dari akun") }
                Text(
                    "Kids Launcher Orang Tua v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParentColors.TextMuted,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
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
        Dialog.Logout -> AlertDialog(
            onDismissRequest = { dialog = Dialog.None },
            title = { Text("Keluar dari akun?") },
            text = { Text("Kamu perlu login lagi untuk memantau anak. Pengaturan di HP anak tidak berubah.") },
            confirmButton = {
                TextButton(onClick = {
                    dialog = Dialog.None
                    onLogout()
                }) { Text("Keluar", color = ParentColors.Red) }
            },
            dismissButton = { TextButton(onClick = { dialog = Dialog.None }) { Text("Batal") } },
        )
    }
}

@Composable
private fun NameDialog(initial: String, busy: Boolean, error: String?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val err = AuthValidation.nameError(name)
    AlertDialog(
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
        confirmButton = { TextButton(onClick = { onSave(name) }, enabled = err == null && !busy) { Text(if (busy) "Menyimpan…" else "Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") } },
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

    AlertDialog(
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
            TextButton(
                enabled = !busy,
                onClick = {
                    submitted = true
                    if (errors.valid) onSave(current, new)
                },
            ) { Text(if (busy) "Menyimpan…" else "Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") } },
    )
}
