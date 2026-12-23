package com.kidslaunch.launcher.ui.components

import com.kidslaunch.shared.brand.BrandShapes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.PinHasher
import com.kidslaunch.launcher.ui.theme.KidsColors
import kotlin.math.roundToInt

/** Titik-titik indikator PIN. `shakeTrigger` dinaikkan setiap PIN salah → titik bergetar. */
@Composable
fun PinDots(
    filled: Int,
    modifier: Modifier = Modifier,
    total: Int = PinHasher.PIN_LENGTH,
    shakeTrigger: Int = 0,
) {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            repeat(3) {
                offsetX.animateTo(18f, tween(45))
                offsetX.animateTo(-18f, tween(45))
            }
            offsetX.animateTo(0f, tween(45))
        }
    }
    Row(
        modifier = modifier.offset { IntOffset(offsetX.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(total) { index ->
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (index < filled) KidsColors.Primary else KidsColors.Primary.copy(alpha = 0.2f)),
            )
        }
    }
}

/**
 * Numpad 0-9 + hapus. Tombol kiri-bawah "Batal" hanya tampil bila [onCancel] tidak null.
 * [enabled] = false saat lockout.
 */
@Composable
fun PinNumpad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { d -> NumKey(d.toString(), enabled) { onDigit(d) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onCancel != null) NumKey("Batal", true, small = true) { onCancel() } else Spacer()
            NumKey("0", enabled) { onDigit('0') }
            NumKey("⌫", enabled) { onDelete() }
        }
    }
}

@Composable
private fun Spacer() {
    Box(Modifier.size(KEY_SIZE))
}

private val KEY_SIZE = 60.dp

@Composable
private fun NumKey(label: String, enabled: Boolean, small: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(KEY_SIZE)
            .clip(BrandShapes.medium)
            .background(if (enabled) KidsColors.KeyBg else KidsColors.KeyBg.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleLarge,
            color = if (enabled) KidsColors.TextPrimary else KidsColors.TextMuted,
        )
    }
}
