package com.kidslaunch.launcher

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.ParentLockButton
import com.kidslaunch.launcher.ui.home.*
import com.kidslaunch.launcher.ui.lock.*
import com.kidslaunch.launcher.ui.pairing.*
import com.kidslaunch.launcher.ui.setup.UsageAccessScreen
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.launcher.ui.theme.SavedKidsTheme
import com.kidslaunch.launcher.ui.unlock.ParentUnlockDialog
import com.kidslaunch.launcher.ui.unlock.ParentUnlockUiState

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
            var showPin by rememberSaveable { mutableStateOf(false) }
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, reviewScale)) {
                SavedKidsTheme { onToggleTheme ->
                    Box(Modifier.fillMaxSize().background(KidsColors.Background), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.widthIn(max = reviewWidth.dp).fillMaxHeight()) {
                            when (screen) {
                                "komi" -> {
                                    var gain by rememberSaveable { mutableStateOf(intent.getIntExtra("gain", 0)) }
                                    var worn by rememberSaveable { mutableStateOf(intent.getStringExtra("wear").orEmpty()) }
                                    HomeScreen(HomeUiState(childName = "Demo", loaded = true), {},
                                        missions = com.kidslaunch.shared.MissionBoard(true, "", 0,
                                            intent.getIntExtra("stars", 7), emptyList(), emptyList(), emptyList(), false),
                                        consumeKomiStars = { gain.also { gain = 0 } },
                                        komiAccessory = worn, onWearKomi = { worn = it })
                                }
                                "pairing" -> PairingScreen(PairingUiState(), {}, {}, {})
                                "pin" -> PinSetupScreen(PinSetupUiState(), {}, {})
                                "usage" -> UsageAccessScreen({})
                                "komi-sleep" -> BedtimeScreen(null, stars = 7)
                                "bedtime" -> BedtimeScreen(null)
                                "over", "over-sent", "over-failed" -> ScreenTimeOverScreen(
                                    null, when (screen) {
                                        "over-sent" -> RequestState.SENT
                                        "over-failed" -> RequestState.FAILED
                                        else -> RequestState.IDLE
                                    }, {},
                                )
                                "home-all", "home-four", "home-offline" -> {
                                    val categories = if (screen == "home-four") listOf(
                                        AppCategory.BELAJAR, AppCategory.GAME, AppCategory.KREATIVITAS, AppCategory.BACA,
                                    ) else AppCategory.entries
                                    HomeScreen(
                                        HomeUiState(
                                            childName = "Bilal", loaded = true, screenTime = ScreenTimeState.Active(90, 35),
                                            apps = categories.map { HomeApp("com.example.${it.name}", it.label, null, null, it) },
                                            syncError = if (screen == "home-offline") "Cek sambungan internet, ya." else null,
                                        ), {}, onToggleTheme = onToggleTheme,
                                    )
                                }
                                else -> HomeScreen(HomeUiState(childName = "Bilal", loaded = true,
                                    apps = listOf(HomeApp("com.example.reader", "Buku cerita", null, null, AppCategory.BACA),
                                        HomeApp("com.example.draw", "Menggambar", null, null, AppCategory.KREATIVITAS)),
                                    screenTime = ScreenTimeState.Active(90, 35)), {}, onToggleTheme = onToggleTheme)
                            }
                            if (screen !in listOf("pairing", "pin", "usage")) {
                                ParentLockButton(onClick = { showPin = true }, modifier = Modifier.align(Alignment.BottomEnd))
                            }
                        }
                        if (showPin) {
                            ParentUnlockDialog(
                                state = ParentUnlockUiState(message = "Pratinjau PIN orang tua", lockoutSecondsLeft = 1),
                                onDigit = {},
                                onDelete = {},
                                onCancel = { showPin = false },
                                onUnlocked = {},
                            )
                        }
                    }
                }
            }
        }
    }
}
