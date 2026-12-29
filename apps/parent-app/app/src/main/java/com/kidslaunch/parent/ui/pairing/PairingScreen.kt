package com.kidslaunch.parent.ui.pairing

import com.kidslaunch.parent.ui.common.ParentScaffold
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.kidslaunch.parent.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.parent.domain.formatCountdown
import com.kidslaunch.parent.domain.remainingSeconds
import com.kidslaunch.parent.ui.common.ParentCard
import com.kidslaunch.parent.ui.common.HeroCard
import com.kidslaunch.parent.ui.common.ButtonTone
import com.kidslaunch.parent.ui.common.ParentTopBar
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.parent.ui.common.ParentButton as BrandButton
import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandShapes
import kotlinx.coroutines.delay
import java.time.Instant

@Composable
fun PairingScreen(
    state: PairingUiState,
    onGenerate: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    ParentScaffold(topBar = { ParentTopBar("Hubungkan HP anak", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .wrapContentHeight(if (state.pairedDeviceName != null) Alignment.CenterVertically else Alignment.Top)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                state.pairedDeviceName != null -> {
                    Image(
                        painterResource(R.drawable.pairing_success), contentDescription = null,
                        modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1.5f),
                    )
                    Text("Yeay, berhasil terhubung!", style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Text("${state.pairedDeviceName} sudah terhubung. Lanjutkan pengaturan di Kana Launcher di HP anak.",
                        modifier = Modifier.widthIn(max = 320.dp), color = ParentColors.TextMuted,
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                    BrandButton(onClick = onDone, modifier = Modifier.padding(top = 8.dp).widthIn(max = 320.dp).fillMaxWidth()) {
                        Text("Selesai")
                    }
                }
                state.loading -> {
                    CircularProgressIndicator()
                    Text("Sedang membuat kode…")
                }
                state.code != null -> CodeContent(state.code, state.expiresAt, onGenerate)
                else -> {
                    Text(state.error ?: "Gagal membuat kode", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    BrandButton(onClick = onGenerate) { Text("Coba lagi") }
                }
            }
        }
    }
}

@Composable
private fun CodeContent(code: String, expiresAt: Instant?, onGenerate: () -> Unit) {
    var remaining by remember(code, expiresAt) {
        mutableLongStateOf(expiresAt?.let { remainingSeconds(it, Instant.now()) } ?: 0)
    }
    LaunchedEffect(code, expiresAt) {
        while (expiresAt != null) {
            remaining = remainingSeconds(expiresAt, Instant.now())
            if (remaining <= 0) break
            delay(1_000)
        }
    }
    val expired = expiresAt != null && remaining <= 0
    HeroCard {
        Text("KODE PENGHUBUNG", style = MaterialTheme.typography.labelSmall, color = ParentColors.OnNightMuted,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val digitSize = (maxWidth.value / (4.6f * LocalDensity.current.fontScale)).coerceAtMost(52f)
            Text(
                code, fontSize = digitSize.sp, fontWeight = FontWeight.Black, fontFamily = com.kidslaunch.shared.brand.BrandFont,
                letterSpacing = (digitSize * .12f).sp, color = if (expired) ParentColors.OnNightMuted else ParentColors.Accent,
            )
        }
        Text("Masukkan kode ini di Kana Launcher.", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            color = ParentColors.Cream, modifier = Modifier.fillMaxWidth())
        if (expired) {
            Text("Kode sudah kedaluwarsa", color = androidx.compose.ui.graphics.Color(0xFFFF8A80), style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
            BrandButton(onClick = onGenerate, modifier = Modifier.fillMaxWidth()) { Text("Buat kode baru") }
        } else {
            if (expiresAt != null) Text("Berlaku ${formatCountdown(remaining)}", style = MaterialTheme.typography.titleMedium,
                color = ParentColors.Cream, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            BrandButton(onClick = onGenerate, tone = ButtonTone.Light, compact = true, modifier = Modifier.fillMaxWidth()) { Text("Buat kode baru") }
        }
    }
    ParentCard {
        BrandLockup("Kana Launcher", subtitle = "Dipasang di HP anak")
        listOf(
            "Buka Kana Launcher dan masukkan kode beserta nama anak.",
            "Buat PIN orang tua, lalu aktifkan akses penggunaan.",
            "Pilih Kana Launcher sebagai aplikasi Home dan ikuti petunjuk perlindungan.",
        ).forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = androidx.compose.foundation.shape.CircleShape, color = ParentColors.Night) {
                    Text("${index + 1}", Modifier.size(28.dp).wrapContentHeight(), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge, color = ParentColors.Cream)
                }
                Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
