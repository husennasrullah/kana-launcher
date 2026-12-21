package com.kidslaunch.parent.ui.screentime

import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material3.CardDefaults
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.domain.DAY_NAMES
import com.kidslaunch.parent.domain.DAY_ORDER
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeScreen(
    state: ScreenTimeUiState,
    onBack: () -> Unit,
    onSave: (day: Int, from: String, until: String, limit: Int, onDone: () -> Unit) -> Unit,
    onDelete: (day: Int, onDone: () -> Unit) -> Unit,
    onRetry: () -> Unit,
    onActionErrorShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    var editingDay by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.actionError) {
        state.actionError?.let {
            snackbar.showSnackbar(it)
            onActionErrorShown()
        }
    }

    Scaffold(
        topBar = {
            ParentTopBar("Jadwal & batas waktu", onBack)
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.error != null -> ErrorState(state.error, onRetry)
                else -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text(
                            "Hari tanpa aturan = waktu layar tidak dibatasi. Ketuk hari untuk mengubah. Perubahan berlaku setelah HP anak menyinkronkan aturan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParentColors.TextMuted,
                        )
                    }
                    items(DAY_ORDER, key = { it }) { day ->
                        DayCard(day, state.rules[day], onClick = { editingDay = day })
                    }
                }
            }
        }
    }

    editingDay?.let { day ->
        ScreenTimeRuleDialog(
            dayName = DAY_NAMES[day],
            existing = state.rules[day],
            saving = state.saving,
            onDismiss = { editingDay = null },
            onSave = { from, until, limit -> onSave(day, from, until, limit) { editingDay = null } },
            onDelete = { onDelete(day) { editingDay = null } },
        )
    }
}

@Composable
private fun DayCard(day: Int, rule: ScreenTimeRuleDto?, onClick: () -> Unit) {
    val today = java.time.LocalDate.now(com.kidslaunch.parent.domain.WIB).dayOfWeek.value % 7 == day
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(
        containerColor = if (today) ParentColors.Tint else androidx.compose.ui.graphics.Color.White)) {
        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(DAY_NAMES[day], style = MaterialTheme.typography.titleMedium)
                if (today) Text("Hari ini", style = MaterialTheme.typography.labelSmall, color = ParentColors.Primary)
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(rule?.let { "${it.allowedFrom}–${it.allowedUntil}" } ?: "Tanpa batas", style = MaterialTheme.typography.bodyMedium)
                Text(rule?.let { "Maks ${formatDuration(it.totalDailyLimitMinutes * 60L)}" } ?: "Ketuk untuk mengatur",
                    style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            }
        }
    }
}
