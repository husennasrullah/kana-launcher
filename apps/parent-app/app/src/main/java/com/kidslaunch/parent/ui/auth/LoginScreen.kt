package com.kidslaunch.parent.ui.auth

import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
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
fun LoginScreen(
    state: AuthUiState,
    onLogin: (email: String, password: String) -> Unit,
    onGoRegister: () -> Unit,
    onErrorShown: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandLockup("Orang Tua")
            Spacer(Modifier.height(20.dp))
            FamilyBanner("Rumah untuk kebiasaan baik.", "Temani anak menjelajahi dunia digital.", illustrated = true)
            Spacer(Modifier.height(28.dp))
            SectionIntro("Selamat datang kembali", "Masuk untuk mendampingi aktivitas anak.")
            Spacer(Modifier.height(28.dp))
            ParentCard {
                AuthForm {
                    AuthTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        error = state.fieldErrors.email,
                        keyboardType = KeyboardType.Email,
                        enabled = !state.loading,
                    )
                    AuthTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Password",
                        error = state.fieldErrors.password,
                        password = true,
                        imeAction = ImeAction.Done,
                        enabled = !state.loading,
                    )
                    AuthSubmitButton("Masuk", state.loading) { onLogin(email, password) }
                    TextButton(onClick = onGoRegister, enabled = !state.loading) { Text("Belum punya akun? Daftar") }
                }
            }
        }
    }
}
