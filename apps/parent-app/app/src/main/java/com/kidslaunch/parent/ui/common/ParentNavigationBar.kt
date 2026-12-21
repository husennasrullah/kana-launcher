package com.kidslaunch.parent.ui.common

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.kidslaunch.parent.ui.theme.ParentColors

/** Shared by real navigation and the debug review, including system inset handling. */
@Composable
fun ParentNavigationBar(selected: String?, onSelect: (String) -> Unit, onAddChild: () -> Unit) {
    val routes = listOf("dashboard", "devices", "report", "settings")
    val labels = listOf("Beranda", "Anak", "Laporan", "Akun")
    val icons = listOf(Icons.Default.Home, Icons.Default.Face, Icons.Default.DateRange, Icons.Default.Person)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Surface(color = ParentColors.Ink, shape = RoundedCornerShape(30.dp), shadowElevation = 5.dp) {
            Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 6.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                routes.forEachIndexed { index, route ->
                    if (index == 2) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            FilledIconButton(onClick = onAddChild, modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ParentColors.Accent, contentColor = ParentColors.Ink)) {
                                Icon(Icons.Default.Add, "Hubungkan HP anak", Modifier.size(28.dp))
                            }
                        }
                    }
                    val active = selected == route
                    Column(Modifier.weight(1f).heightIn(min = 48.dp).semantics { this.selected = active }
                        .clickable(role = Role.Tab, onClick = { onSelect(route) }).padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Surface(shape = CircleShape, color = if (active) Color.White else Color.Transparent) {
                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                Icon(icons[index], null, Modifier.size(21.dp), tint = if (active) ParentColors.Primary else Color(0xFFD5D5CE))
                            }
                        }
                        Text(labels[index], color = if (active) Color.White else Color(0xFFBBBBB4),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
