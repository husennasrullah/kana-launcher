package com.kidslaunch.parent.ui.subscription

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.kidslaunch.parent.domain.isSafePaymentUrl
import com.kidslaunch.parent.ui.theme.ParentTheme

/**
 * Membuka halaman pembayaran Midtrans Snap (`redirectUrl` dari `POST /subscription/create`).
 * Activity ini TIDAK tahu apakah pembayaran berhasil; ia hanya ditutup pengguna, lalu pemanggil memanggil
 * `GET /subscription` untuk melihat hasil sebenarnya (webhook Midtrans yang mengaktifkan paket di server).
 */
class MidtransWebViewActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    @SuppressLint("SetJavaScriptEnabled") // Snap membutuhkan JavaScript
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)
        if (!isSafePaymentUrl(url)) {
            finish()
            return
        }
        // Back sama seperti tombol tutup. onBackPressed() tidak dipanggil lagi di Android 16 dengan targetSdk 36.
        onBackPressedDispatcher.addCallback(this) { closeAndCheck() }
        setContent {
            ParentTheme {
                var loading by remember { mutableStateOf(true) }
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Pembayaran") },
                            navigationIcon = {
                                IconButton(onClick = ::closeAndCheck) { Icon(Icons.Filled.Close, contentDescription = "Tutup") }
                            },
                        )
                    },
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        if (loading) CircularProgressIndicator()
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, u: String?) {
                                            loading = false
                                        }

                                        // Pembayaran e-wallet/bank dapat membuka app lain lewat skema khusus; biarkan sistem menanganinya
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                            val target = request?.url ?: return false
                                            if (target.scheme == "https") return false
                                            if (target.scheme == "http") return true
                                            if (target.scheme !in setOf("gojek", "shopeepay", "dana", "ovo", "linkaja")) return true
                                            return runCatching {
                                                startActivity(Intent(Intent.ACTION_VIEW, target))
                                                true
                                            }.getOrDefault(true)
                                        }
                                    }
                                    loadUrl(url!!)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    private fun closeAndCheck() {
        setResult(Activity.RESULT_OK)
        finish()
    }

    companion object {
        private const val EXTRA_URL = "url"
        fun intent(context: Context, url: String) =
            Intent(context, MidtransWebViewActivity::class.java).putExtra(EXTRA_URL, url)
    }
}

/** Contract sederhana: input = redirectUrl, output = Unit saat halaman ditutup. */
class PaymentContract : ActivityResultContract<String, Unit>() {
    override fun createIntent(context: Context, input: String) = MidtransWebViewActivity.intent(context, input)
    override fun parseResult(resultCode: Int, intent: Intent?) = Unit
}
