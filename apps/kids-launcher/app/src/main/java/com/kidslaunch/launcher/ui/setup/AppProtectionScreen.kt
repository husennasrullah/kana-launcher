package com.kidslaunch.launcher.ui.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.components.*
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.shared.brand.BrandLockup

/** Separate prominent disclosure, before opening Android's accessibility permission UI. */
@Composable
fun AppProtectionScreen(onAccept: () -> Unit, onDecline: () -> Unit) {
    KidsSkyBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KidsCard {
                BrandLockup("Kana Launcher", dark = KidsColors.Dark)
                Text("Perlindungan aplikasi", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("Ayah/Bunda, izinkan Kana Launcher memakai layanan Aksesibilitas untuk mengenali aplikasi yang sedang dibuka dan kembali ke layar anak jika aplikasi tidak diizinkan atau waktu bermain habis.",
                    style = MaterialTheme.typography.bodyLarge, color = KidsColors.TextMuted)
                Text("Layanan ini mengakses nama paket aplikasi dan identitas halaman saat aplikasi berganti. Tidak membaca pesan, teks layar, isi notifikasi, atau mengambil screenshot. Identitas halaman diproses sementara di HP dan tidak dikirim ke server. Nama paket aplikasi yang diblokir dapat dikirim ke server Kana Launcher untuk pemberitahuan kepada orang tua, seperti laporan percobaan aplikasi pada mode dasar.",
                    style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                Text("Ini pembatasan setelah aplikasi terbuka, bukan kunci sistem penuh. Izin dapat dimatikan melalui Setelan Aksesibilitas. Jika tidak diaktifkan, mode dasar bisa gagal menarik aplikasi kembali, termasuk yang dibuka lewat notifikasi.",
                    style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                KidsButton(onClick = onAccept) { Text("Setuju, buka Setelan") }
                Text("Di Setelan, pilih Perlindungan Aplikasi Anak lalu aktifkan. Android mungkin meminta langkah tambahan untuk APK yang dipasang manual.",
                    style = MaterialTheme.typography.bodySmall, color = KidsColors.TextMuted)
                TextButton(onClick = onDecline) { Text("Tidak setuju, gunakan mode dasar", color = KidsColors.TextMuted) }
            }
        }
    }
}
