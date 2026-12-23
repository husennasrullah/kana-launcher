package com.kidslaunch.launcher.ui.pairing

import com.kidslaunch.shared.brand.BrandLockup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.components.KidsCard
import com.kidslaunch.launcher.ui.components.KidsSkyBackdrop
import com.kidslaunch.launcher.ui.components.PinDots
import com.kidslaunch.launcher.ui.components.PinNumpad
import com.kidslaunch.launcher.ui.components.PlayIllustration
import com.kidslaunch.launcher.ui.theme.KidsColors

@Composable
fun PinSetupScreen(
    state: PinSetupUiState,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
) {
    val title = if (state.step == PinSetupStep.ENTER) "Buat PIN Orang Tua" else "Ulangi PIN"
    val subtitle = if (state.step == PinSetupStep.ENTER) {
        "PIN 6 digit ini dipakai orang tua untuk keluar dari mode anak. Jangan beri tahu anak."
    } else {
        "Masukkan PIN yang sama sekali lagi."
    }

    KidsSkyBackdrop(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
    KidsCard {
        BrandLockup("Kana Launcher", dark = KidsColors.Dark)
        PlayIllustration("LOCK")
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted, textAlign = TextAlign.Center)
        PinDots(filled = state.input.length, shakeTrigger = state.shakeTrigger)
        Text(
            text = state.error.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        PinNumpad(onDigit = onDigit, onDelete = onDelete)
    }
    }
    }
}
