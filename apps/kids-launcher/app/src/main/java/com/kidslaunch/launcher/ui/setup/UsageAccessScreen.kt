package com.kidslaunch.launcher.ui.setup

import com.kidslaunch.shared.brand.BrandLockup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.kidslaunch.launcher.ui.components.KidsButton
import com.kidslaunch.launcher.ui.components.KidsCard
import com.kidslaunch.launcher.ui.components.KidsSkyBackdrop
import com.kidslaunch.launcher.ui.components.PlayIllustration
import com.kidslaunch.launcher.ui.theme.KidsColors

/**
 * Layar untuk ORANG TUA: izin yang harus diberikan manual. Tanpa Usage Access, waktu layar
 * tidak bisa dihitung dan app di luar whitelist tidak bisa dicegah.
 * Tombol memakai PIN yang sama lewat dialog 🔒 bila sudah ada; di sini cukup mengarahkan ke Settings.
 */
@Composable
fun UsageAccessScreen(onOpenSettings: () -> Unit) {
    KidsSkyBackdrop(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
    KidsCard {
        BrandLockup("Kana Launcher", dark = KidsColors.Dark)
        PlayIllustration("LOCK")
        Text(
            "Satu langkah lagi untuk Ayah/Bunda",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            "Aktifkan \"Akses data penggunaan\" untuk Kana Launcher supaya waktu bermain bisa dihitung dan " +
                "aplikasi lain tidak bisa dibuka anak.",
            style = MaterialTheme.typography.bodyLarge,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
        )
        Text(
            "Pengaturan → Akses khusus aplikasi → Akses data penggunaan → Kana Launcher → Izinkan",
            style = MaterialTheme.typography.bodyMedium,
            color = KidsColors.TextMuted,
            textAlign = TextAlign.Center,
        )
        KidsButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 8.dp)) {
            Text("Buka Pengaturan", style = MaterialTheme.typography.labelLarge)
        }
    }
    }
    }
}
