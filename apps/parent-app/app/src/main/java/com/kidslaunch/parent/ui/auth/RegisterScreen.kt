package com.kidslaunch.parent.ui.auth

import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun RegisterScreen(
    state: AuthUiState,
    onRegister: (name: String, email: String, password: String, confirm: String) -> Unit,
    onGoLogin: () -> Unit,
    onErrorShown: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            onErrorShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).imePadding().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            BrandLockup("Kana Parent", Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            FamilyBanner("Langkah awal yang baik", "Bangun kebiasaan digital sehat bersama keluarga.", illustrated = true)
            Spacer(Modifier.height(24.dp))
            SectionIntro("Buat akun orang tua", "Satu akun untuk mendampingi perangkat anak.")
            Spacer(Modifier.height(28.dp))
            ParentCard {
                AuthForm {
                    AuthTextField(name, { name = it }, "Nama", state.fieldErrors.name, enabled = !state.loading)
                    AuthTextField(
                        email, { email = it }, "Email", state.fieldErrors.email,
                        keyboardType = KeyboardType.Email, enabled = !state.loading,
                    )
                    AuthTextField(
                        password, { password = it }, "Password (min. 8 karakter)", state.fieldErrors.password,
                        password = true, enabled = !state.loading,
                    )
                    AuthTextField(
                        confirm, { confirm = it }, "Konfirmasi password", state.fieldErrors.confirm,
                        password = true, imeAction = ImeAction.Done, enabled = !state.loading,
                    )
                    AuthSubmitButton("Daftar", state.loading) { onRegister(name, email, password, confirm) }
                    TextButton(onClick = onGoLogin, enabled = !state.loading, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) { Text("Sudah punya akun? Masuk", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}
