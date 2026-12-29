package com.kidslaunch.parent.ui.notifications

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.ParentNotificationDto
import com.kidslaunch.parent.domain.WIB
import com.kidslaunch.parent.domain.parseInstant
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timestamp = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'WIB'", Locale.forLanguageTag("id-ID")).withZone(WIB)

@Composable
fun NotificationsScreen(
    state: NotificationsState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (ParentNotificationDto) -> Unit,
) {
    val context = LocalContext.current
    ParentScaffold(topBar = { ParentTopBar("Notifikasi", onBack) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.items == null && state.error != null -> ErrorState(state.error, onRetry)
                state.items == null -> FullScreenLoading()
                else -> LazyColumn(
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.error?.let { message -> item { Text(message, color = ParentColors.Red) } }
                    if (state.items.isEmpty()) {
                        item {
                            EmptyPanel(
                                "Belum ada notifikasi",
                                "Permintaan tambahan waktu dan kabar dari HP anak akan muncul di sini.",
                                illustration = R.drawable.empty_inbox,
                                modifier = Modifier.fillParentMaxHeight(),
                            )
                        }
                    }
                    items(state.items, key = { it.id }) { notification ->
                        ParentCard(onClick = { onOpen(notification) }) {
                            Text(notification.title, style = MaterialTheme.typography.titleMedium)
                            Text(notification.body, style = MaterialTheme.typography.bodyMedium)
                            parseInstant(notification.createdAt)?.let {
                                Text(timestamp.format(it), style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                            }
                            if (notification.type == "TIME_REQUEST") {
                                Text("Buka kontrol jarak jauh", color = ParentColors.Primary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    item {
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        }) { Text("Pengaturan notifikasi Android") }
                    }
                }
            }
        }
    }
}
