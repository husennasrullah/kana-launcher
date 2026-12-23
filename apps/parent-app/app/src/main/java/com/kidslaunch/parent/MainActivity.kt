package com.kidslaunch.parent

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.kidslaunch.parent.ui.navigation.ParentNavGraph
import com.kidslaunch.parent.ui.theme.ParentTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.WHITE),
        )
        setContent {
            ParentTheme {
                val state by viewModel.authState.collectAsState()
                NotificationPermissionRequest(enabled = state == AuthState.LoggedIn)
                // Selama Checking (DataStore dibaca, <100 ms) layar dibiarkan kosong agar tidak berkedip Login → Dashboard
                if (state != AuthState.Checking) {
                    ParentNavGraph(loggedIn = state == AuthState.LoggedIn)
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionRequest(enabled: Boolean) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(enabled) {
        if (enabled && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
