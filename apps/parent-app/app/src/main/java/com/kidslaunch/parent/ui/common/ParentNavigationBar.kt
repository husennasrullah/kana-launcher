package com.kidslaunch.parent.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.theme.ParentColors

private data class ParentTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    ParentTab("dashboard", "Beranda", Icons.Default.Home),
    ParentTab("devices", "Anak", Icons.Default.Face),
    ParentTab("report", "Laporan", Icons.Default.DateRange),
    ParentTab("settings", "Akun", Icons.Default.Person),
)

@Composable
fun ParentNavigationBar(selected: String?, onSelect: (String) -> Unit, onAddChild: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding()) {
        val compact = maxWidth / LocalDensity.current.fontScale < 300.dp
        Surface(
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 20.dp, vertical = 10.dp),
            color = ParentColors.Ink,
            shape = RoundedCornerShape(30.dp),
            shadowElevation = 4.dp,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    if (index == 2) {
                        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                            IconButton(
                                onClick = onAddChild, modifier = Modifier.size(48.dp).clip(CircleShape)
                                    .background(ParentColors.Accent),
                            ) {
                                Icon(Icons.Default.Add, "Hubungkan HP anak", Modifier.size(26.dp), tint = ParentColors.Ink)
                            }
                        }
                    }
                    val active = selected == tab.route
                    val contentColor = if (active) Color.White else ParentColors.OnNightMuted
                    val width = if (compact && (index == 1 || index == 3)) Modifier.width(48.dp) else Modifier.weight(1f)
                    Column(
                        width.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                            .semantics { this.selected = active }
                            .clickable(role = Role.Tab, onClick = { onSelect(tab.route) }).padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            Modifier.size(30.dp).background(if (active) Color.White else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(tab.icon, null, Modifier.size(20.dp), tint = if (active) ParentColors.Primary else contentColor)
                        }
                        Text(tab.label, color = contentColor, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
