package com.kidslaunch.launcher.ui.lock

import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandButton as Button
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kidslaunch.launcher.ui.components.PlayIllustration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.Formatters
import com.kidslaunch.launcher.domain.NextWindow
import com.kidslaunch.launcher.ui.theme.KidsColors

enum class RequestState { IDLE, SENDING, SENT, FAILED }

/** Jatah main hari ini habis. Tombol "Minta Izin" mengirim notifikasi ke orang tua. */
@Composable
fun ScreenTimeOverScreen(
    next: NextWindow?,
    requestState: RequestState,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KidsColors.Background, KidsColors.NightTop)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        BrandLockup("Anak", Modifier.fillMaxWidth(), dark = true)
        PlayIllustration("BEAR", Modifier.size(180.dp))
        Text("HEBAT, HARI INI!", style = MaterialTheme.typography.labelMedium, color = KidsColors.Primary)
        Text("Waktunya istirahat!", style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextDark, textAlign = TextAlign.Center)
        Text(
            "Waktu layar hari ini sudah selesai. Yuk, bermain di luar layar! Kamu bisa kembali ${Formatters.nextWindow(next)}.",
            style = MaterialTheme.typography.bodyLarge,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
        )

        Button(
            onClick = onRequestPermission,
            enabled = requestState == RequestState.IDLE || requestState == RequestState.FAILED,
            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KidsColors.Primary, contentColor = KidsColors.OnPrimary),
        ) {
            when (requestState) {
                RequestState.SENDING -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp, color = KidsColors.TextDark)
                RequestState.SENT -> Text("Sudah dikirim ✅", style = MaterialTheme.typography.labelLarge)
                else -> Text("Minta Izin ke Ayah/Bunda", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (requestState == RequestState.FAILED) {
            Text("Gagal mengirim. Coba lagi ya.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        if (requestState == RequestState.SENT) {
            Text("Ayah/Bunda sudah diberi tahu.", color = KidsColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Di luar jam yang diizinkan (malam/terlalu pagi). */
@Composable
fun BedtimeScreen(next: NextWindow?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KidsColors.NightTop, KidsColors.NightBottom)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        BrandLockup("Anak", Modifier.fillMaxWidth(), dark = true)
        PlayIllustration("MOON", Modifier.size(180.dp))
        Text("WAKTU TENANG", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFFD98C))
        Text("Sampai jumpa nanti", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
        Text(
            "Petualangan kita beristirahat dulu. Peluk Ayah/Bunda, atau nikmati cerita bersama. Main lagi ${Formatters.nextWindow(next)}.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
    }
}
