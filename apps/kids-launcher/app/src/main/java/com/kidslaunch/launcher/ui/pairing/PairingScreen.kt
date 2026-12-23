package com.kidslaunch.launcher.ui.pairing

import com.kidslaunch.shared.brand.BrandLockup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.launcher.ui.components.KidsButton
import com.kidslaunch.launcher.ui.components.KidsCard
import com.kidslaunch.launcher.ui.components.KidsFieldShape
import com.kidslaunch.launcher.ui.components.KidsSkyBackdrop
import com.kidslaunch.launcher.ui.components.kidsTextFieldColors
import com.kidslaunch.launcher.ui.components.PlayIllustration
import com.kidslaunch.launcher.ui.theme.KidsColors

@Composable
fun PairingScreen(
    state: PairingUiState,
    onCodeChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
) {
    KidsSkyBackdrop(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
    KidsCard {
        BrandLockup("Kana Launcher", dark = KidsColors.Dark)
        Text(
            "Masukkan kode penghubung",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            "Buka Kana Parent, pilih Hubungkan HP anak, lalu masukkan kodenya di sini.",
            style = MaterialTheme.typography.bodyMedium,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
        )

        OutlinedTextField(
            value = state.code,
            onValueChange = onCodeChange,
            label = { Text("Kode penghubung (6 karakter)") },
            singleLine = true,
            enabled = !state.isLoading,
            textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center, letterSpacing = 6.sp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
            shape = KidsFieldShape,
            colors = kidsTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.childName,
            onValueChange = onNameChange,
            label = { Text("Nama anak") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            shape = KidsFieldShape,
            colors = kidsTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        )

        if (state.error != null) {
            Text(
                state.error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        KidsButton(
            onClick = onSubmit,
            enabled = state.canSubmit,
            modifier = Modifier.padding(top = 20.dp),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(Modifier.size(24.dp), color = KidsColors.OnPrimary, strokeWidth = 3.dp)
            } else {
                Text("Hubungkan HP Anak", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (onOpenSettings != null) {
            TextButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 8.dp)) {
                Text("Nanti saja, buka pengaturan HP", color = KidsColors.TextPrimary)
            }
        }
    }
    }
    }
}
