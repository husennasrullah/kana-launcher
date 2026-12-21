package com.kidslaunch.launcher.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kidslaunch.launcher.domain.AppCategory
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.theme.KidsTheme

/** Preview fixtures stay local; they never enter the real whitelist or API. */
private fun sampleApps() = AppCategory.entries.map { category ->
    HomeApp("preview.${category.name}", category.label, null, null, category)
}

@Preview(name = "Home • phone", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun HomePhonePreview() {
    KidsTheme { HomeScreen(HomeUiState("Alya", sampleApps(), ScreenTimeState.Active(120, 35), true), {}) }
}

@Preview(name = "Home • small phone", widthDp = 320, heightDp = 640, showBackground = true)
@Composable
private fun HomeSmallPreview() {
    KidsTheme { HomeScreen(HomeUiState("Muhammad Abdurrahman", sampleApps().take(3), loaded = true), {}) }
}

@Preview(name = "Home • tablet", widthDp = 800, heightDp = 1024, showBackground = true)
@Composable
private fun HomeTabletPreview() {
    KidsTheme { HomeScreen(HomeUiState("Alya", sampleApps(), loaded = true), {}) }
}

@Preview(name = "Home • empty", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    KidsTheme { HomeScreen(HomeUiState(childName = "Alya", loaded = true), {}) }
}
