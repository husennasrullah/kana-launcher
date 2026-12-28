package com.kidslaunch.launcher.ui.lock

import com.kidslaunch.launcher.ui.KOMI_ENABLED
import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandShapes
import com.kidslaunch.shared.brand.BrandButton as Button
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.kidslaunch.launcher.R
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.Formatters
import com.kidslaunch.launcher.domain.NextWindow
import com.kidslaunch.launcher.ui.theme.KidsColors

enum class RequestState { IDLE, SENDING, SENT, FAILED }

@Composable
private fun RestIllustration(stars: Int?, fallback: String) {
    when {
        !KOMI_ENABLED || stars == null -> PlayIllustration(fallback, Modifier.size(180.dp))
        stars == 0 -> Image(painterResource(R.drawable.komi_telur), "Telur Komi", Modifier.size(180.dp))
        else -> Image(painterResource(R.drawable.komi_tidur), "Komi sedang tidur", Modifier.size(180.dp))
    }
}

/** Jatah main hari ini habis. Tombol "Minta Izin" mengirim notifikasi ke orang tua. */
@Composable
fun ScreenTimeOverScreen(
    next: NextWindow?,
    requestState: RequestState,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    stars: Int? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KidsColors.Background, KidsColors.BackdropBottom)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        BrandLockup("Kana Launcher", Modifier.fillMaxWidth(), dark = KidsColors.Dark)
        RestIllustration(stars, "BEAR")
        Text("Waktunya istirahat!", style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
        Text(
            "Hebat! Yuk, main di luar layar. Kita ketemu lagi ${Formatters.nextWindow(next)}.",
            style = MaterialTheme.typography.bodyLarge,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
        )

        if (requestState == RequestState.SENT) {
            Surface(color = KidsColors.TileBg, shape = BrandShapes.large) {
                Column(
                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Permintaan terkirim", color = KidsColors.TextPrimary, style = MaterialTheme.typography.titleSmall)
                    Text("Tunggu jawaban Ayah/Bunda, ya.", color = KidsColors.TextMuted,
                        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            }
        } else {
            Button(
                onClick = onRequestPermission,
                enabled = requestState != RequestState.SENDING,
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KidsColors.Primary, contentColor = KidsColors.OnPrimary),
            ) {
                if (requestState == RequestState.SENDING) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp, color = KidsColors.TextPrimary)
                } else {
                    Text("Minta Izin ke Ayah/Bunda", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
        }
        if (requestState == RequestState.FAILED) {
            Text("Gagal mengirim. Coba lagi ya.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

/** Di luar jam yang diizinkan (malam/terlalu pagi). */
@Composable
fun BedtimeScreen(next: NextWindow?, modifier: Modifier = Modifier, stars: Int? = null) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KidsColors.BackdropBottom, KidsColors.RestBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        BrandLockup("Kana Launcher", Modifier.fillMaxWidth(), dark = KidsColors.Dark)
        RestIllustration(stars, "MOON")
        Text("Sampai jumpa nanti", style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
        Text(
            "Peluk Ayah/Bunda dulu, ya. Main lagi ${Formatters.nextWindow(next)}.",
            style = MaterialTheme.typography.bodyLarge,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
        )
    }
}
