package com.kidslaunch.launcher.ui.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.components.*
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.shared.brand.BrandLockup

@Composable
fun DefaultHomeScreen(onRequestDefaultHome: () -> Unit) {
    KidsSkyBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KidsCard {
                BrandLockup("Kana Launcher", dark = KidsColors.Dark)
                PlayIllustration("LOCK")
                Text("Jadikan layar utama anak", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(
                    "Ayah/Bunda, pilih Kana Launcher sebagai aplikasi Home default agar tombol Home kembali ke ruang anak.",
                    style = MaterialTheme.typography.bodyLarge, color = KidsColors.TextMuted, textAlign = TextAlign.Center,
                )
                Text(
                    "Tekan tombol di bawah, pilih Kana Launcher, lalu konfirmasi pilihan. Di beberapa HP, pilih melalui Setelan → Aplikasi default → Launcher.",
                    style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted, textAlign = TextAlign.Center,
                )
                KidsButton(onClick = onRequestDefaultHome, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Pilih layar utama", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
