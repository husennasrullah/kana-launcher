package com.kidslaunch.launcher

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.AppCategory
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.home.*
import com.kidslaunch.launcher.ui.lock.*
import com.kidslaunch.launcher.ui.pairing.*
import com.kidslaunch.launcher.ui.setup.UsageAccessScreen
import com.kidslaunch.launcher.ui.theme.KidsTheme

/** Debug-only visual fixtures; never reads/changes pairing, PIN, rules or account data. */
class KidsUiReviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        val screen = intent.getStringExtra("screen") ?: "home"
        val reviewWidth = intent.getIntExtra("widthDp", 10000)
        val reviewScale = intent.getFloatExtra("fontScale", 1f)
        setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, reviewScale)) {
                KidsTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.widthIn(max = reviewWidth.dp).fillMaxHeight()) {
                            when (screen) {
                                "pairing" -> PairingScreen(PairingUiState(), {}, {}, {})
                                "pin" -> PinSetupScreen(PinSetupUiState(), {}, {})
                                "usage" -> UsageAccessScreen({})
                                "bedtime" -> BedtimeScreen(null)
                                "over" -> ScreenTimeOverScreen(null, RequestState.IDLE, {})
                                else -> HomeScreen(HomeUiState(childName = "Bilal", loaded = true,
                                    apps = listOf(HomeApp("com.example.reader", "Buku cerita", null, null, AppCategory.BACA),
                                        HomeApp("com.example.draw", "Menggambar", null, null, AppCategory.KREATIVITAS)),
                                    screenTime = ScreenTimeState.Active(90, 35)), {})
                            }
                        }
                    }
                }
            }
        }
    }
}
