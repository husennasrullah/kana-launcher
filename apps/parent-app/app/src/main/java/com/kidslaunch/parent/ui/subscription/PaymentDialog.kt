package com.kidslaunch.parent.ui.subscription

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kidslaunch.parent.domain.decodePngDataUrl
import com.kidslaunch.parent.domain.formatRupiah
import com.kidslaunch.parent.domain.isPaymentReturnUrl
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.parent.ui.common.ParentButton as BrandButton

/**
 * Popup halaman bayar QRIS SumoPod (`redirectUrl` dari `POST /subscription/create`).
 * Popup ini TIDAK tahu apakah pembayaran berhasil; setelah [onClose] pemanggil mengecek `GET /subscription`,
 * karena webhook di server yang mengaktifkan paket.
 */
@Composable
fun PaymentDialog(url: String, amount: Long, onClose: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val close by rememberUpdatedState(onClose)

    Dialog(
        onDismissRequest = onClose,
        // Ketukan tidak sengaja di luar popup tidak boleh menutup pembayaran
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Surface(
            Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Bayar ${formatRupiah(amount)}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Tutup") }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            paymentWebView(ctx, onLoaded = { loading = false }, onFinished = { close() }).also {
                                webView = it
                                it.loadUrl(url)
                            }
                        },
                        onRelease = {
                            webView = null
                            it.destroy()
                        },
                    )
                    if (loading) CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrandButton(
                        onClick = { webView?.let(::saveQrFromPage) },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Simpan QR ke Galeri") }
                    Text(
                        "Bayar dari HP ini: simpan QR, lalu buka dari galeri di aplikasi bank atau e-wallet.",
                        Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ParentColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled") // Halaman bayar membutuhkan JavaScript
private fun paymentWebView(context: Context, onLoaded: () -> Unit, onFinished: () -> Unit) = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    // Tautan unduh milik halaman itu sendiri; WebView mengabaikan URL data: tanpa ini
    setDownloadListener { link, _, _, _, _ -> saveQr(context, link) }
    webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) = onLoaded()

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val target = request?.url ?: return false
            if (isPaymentReturnUrl(target.toString())) {
                onFinished()
                return true
            }
            if (target.scheme == "https") return false
            if (target.scheme in EWALLET_SCHEMES) openExternal(context, target)
            return true
        }
    }
}

private val EWALLET_SCHEMES = setOf("gojek", "shopeepay", "dana", "ovo", "linkaja")

private fun openExternal(context: Context, target: Uri) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target)) }
}

/** Mengambil gambar QR dari tautan unduh di halaman; QR baru ada setelah halaman selesai memuat pembayarannya. */
private fun saveQrFromPage(webView: WebView) {
    val script = "(document.querySelector('a[download][href^=\"data:image/png\"]') || {}).href || ''"
    webView.evaluateJavascript(script) { result ->
        val link = result.orEmpty().trim('"')
        if (link.startsWith("data:")) {
            saveQr(webView.context, link)
        } else {
            Toast.makeText(webView.context, "QR belum tampil. Tunggu sebentar.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun saveQr(context: Context, link: String) {
    val saved = decodePngDataUrl(link)?.let { saveToGallery(context, it) } ?: false
    val text = if (saved) "QR tersimpan di Galeri" else "QR tidak bisa disimpan. Ambil screenshot saja."
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
}

/** Android 9 ke bawah butuh izin penyimpanan; di sana pengguna diarahkan mengambil screenshot. */
private fun saveToGallery(context: Context, png: ByteArray): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "qris-kids-launcher-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { it.write(png) } != null
    }.getOrDefault(false)
}
