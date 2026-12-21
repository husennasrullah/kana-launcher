package com.kidslaunch.parent.ui.pairing

import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandOutlinedButton as OutlinedButton
import com.kidslaunch.shared.brand.BrandButton as Button
import com.kidslaunch.parent.ui.common.ParentTopBar
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.parent.domain.formatCountdown
import com.kidslaunch.parent.domain.remainingSeconds
import com.kidslaunch.parent.ui.theme.ParentColors
import kotlinx.coroutines.delay
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingScreen(
    state: PairingUiState,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    Scaffold(
        topBar = {
            ParentTopBar("Hubungkan perangkat", onBack)
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BrandLockup("Orang Tua")
            FamilyBanner("Satu keluarga, satu koneksi", "Masukkan kode ini di Kids Launcher Anak.")
            when {
                state.pairedDeviceName != null -> PairedContent(state.pairedDeviceName, onDone)
                state.loading -> CircularProgressIndicator()
                state.code != null -> CodeContent(state.code, state.expiresAt, onGenerate)
                else -> {
                    Text(state.error ?: "Gagal membuat kode", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Button(onClick = onGenerate) { Text("Coba lagi") }
                }
            }
        }
    }
}

@Composable
private fun CodeContent(code: String, expiresAt: Instant?, onGenerate: () -> Unit) {
    var remaining by remember(code) { mutableLongStateOf(expiresAt?.let { remainingSeconds(it, Instant.now()) } ?: 0) }
    LaunchedEffect(code, expiresAt) {
        while (expiresAt != null) {
            remaining = remainingSeconds(expiresAt, Instant.now())
            if (remaining <= 0) break
            delay(1_000)
        }
    }
    val expired = expiresAt != null && remaining <= 0

    Text("Buka Kids Launcher Anak di HP anak, lalu masukkan kode berikut.", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    Box(
        Modifier.fillMaxWidth()
            .background(
                if (expired) ParentColors.TextMuted.copy(alpha = 0.15f) else ParentColors.Primary.copy(alpha = 0.1f),
                RoundedCornerShape(16.dp),
            )
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code,
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 6.sp,
            color = if (expired) ParentColors.TextMuted else ParentColors.Primary,
        )
    }
    if (expired) {
        Text("Kode sudah kedaluwarsa", color = ParentColors.Red)
        Button(onClick = onGenerate) { Text("Buat kode baru") }
    } else {
        Text("Berlaku ${formatCountdown(remaining)}", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onGenerate) { Text("Buat kode baru") }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "1. Pasang Kids Launcher Anak di HP anak dan jadikan aplikasi Home.\n" +
            "2. Buka layar Hubungkan perangkat.\n" +
            "3. Masukkan 6 karakter kode di atas.\n\n" +
            "Halaman ini akan memberi tahu otomatis saat HP anak terhubung.",
        style = MaterialTheme.typography.bodyMedium,
        color = ParentColors.TextMuted,
    )
}

@Composable
private fun PairedContent(name: String, onDone: () -> Unit) {
    Text("Terhubung!", style = MaterialTheme.typography.headlineMedium, color = ParentColors.Green)
    Text("$name berhasil dipasangkan.", textAlign = TextAlign.Center)
    Button(onClick = onDone) { Text("Selesai") }
}
