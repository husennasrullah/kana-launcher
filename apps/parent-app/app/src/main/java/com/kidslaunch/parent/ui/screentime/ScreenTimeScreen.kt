package com.kidslaunch.parent.ui.screentime

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.domain.DAY_NAMES
import com.kidslaunch.parent.domain.DAY_ORDER
import com.kidslaunch.parent.domain.WIB
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.LocalDate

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
                else -> LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text(
                            "Atur kapan anak boleh bermain dan berapa lama layar boleh digunakan.",
                            style = MaterialTheme.typography.bodyMedium,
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
    val today = LocalDate.now(WIB).dayOfWeek.value % 7 == day
    val strong = if (today) ParentColors.Cream else ParentColors.Ink
    val muted = if (today) ParentColors.OnNightMuted else ParentColors.TextMuted
    val dayName = DAY_NAMES[day]
    ParentSurface(
        Modifier.fillMaxWidth(), onClick = onClick,
        color = if (today) ParentColors.Night else ParentColors.Card,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(13.dp),
                color = if (today) ParentColors.Accent else if (rule != null) ParentColors.Sky else ParentColors.Butter) {
                Text(dayName.take(3), Modifier.semantics { contentDescription = dayName }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium, color = ParentColors.Ink)
            }
            Box(Modifier.weight(1f)) {
                if (today || rule == null) {
                    Text(if (today) "Hari ini" else "Bebas bermain", style = MaterialTheme.typography.bodySmall, color = strong)
                }
            }
            Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.End) {
                Text(rule?.let { "${it.allowedFrom} – ${it.allowedUntil}" } ?: "Tanpa batas",
                    style = MaterialTheme.typography.titleSmall, color = strong, textAlign = TextAlign.End)
                if (rule != null) {
                    Text("Maks ${formatDuration(rule.totalDailyLimitMinutes * 60L, longUnits = true)}",
                        style = MaterialTheme.typography.bodySmall, color = muted, textAlign = TextAlign.End)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = strong, modifier = Modifier.size(18.dp))
        }
    }
}
