package com.kidslaunch.launcher.ui.components

import com.kidslaunch.shared.brand.BrandButton as Button
import com.kidslaunch.shared.brand.BrandShapes
import com.kidslaunch.shared.brand.BrandColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.theme.KidsColors
import kotlin.math.cos
import kotlin.math.sin

val KidsFieldShape = BrandShapes.small

@Composable
fun kidsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = KidsColors.FieldBorder,
    focusedContainerColor = KidsColors.Background,
    unfocusedContainerColor = KidsColors.Background,
)

@Composable
fun KidsButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Button(onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 58.dp),
        colors = ButtonDefaults.buttonColors(containerColor = KidsColors.Primary, contentColor = KidsColors.OnPrimary),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp), content = content)
}

@Composable
fun KidsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = BrandShapes.large, color = KidsColors.TileBg, shadowElevation = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun KidsSkyBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = KidsColors
    Box(modifier.background(Brush.verticalGradient(listOf(colors.Background, colors.BackdropBottom)))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val hill = Path().apply {
                moveTo(0f, h * .94f)
                cubicTo(w * .32f, h * .88f, w * .66f, h * .98f, w, h * .93f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill, colors.Terrain)
            for (i in 0 until if (colors.Dark) 7 else 0) {
                val x = (.55f + (i * 13 % 43) / 100f) * w
                val y = (.03f + (i * 7 % 24) / 100f) * h
                val radius = if (i % 3 == 0) 1.5.dp else 1.dp
                drawCircle(colors.TextPrimary.copy(alpha = .52f), radius.toPx(), Offset(x, y))
            }
        }
        content()
    }
}

/**
 * Gambar kecil dengan gaya astronot di beranda: garis tepi navy tebal, warna cerah, kilau krem.
 * Digambar di ruang koordinat 100 × 100.
 */
@Composable
fun PlayIllustration(kind: String, modifier: Modifier = Modifier) {
    Canvas(modifier.size(92.dp)) {
        val scale = size.minDimension / 100f
        with(drawContext.canvas) {
            save()
            scale(scale, scale)
            val ink = BrandColors.Navy
            val cream = BrandColors.Cream
            val orange = BrandColors.Orange
            val yellow = Color(0xFFFFD257)
            val outline = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun shape(c: Color, path: Path) { drawPath(path, c); drawPath(path, ink, style = outline) }
            fun circle(c: Color, r: Float, x: Float, y: Float, line: Boolean = true) {
                drawCircle(c, r, Offset(x, y))
                if (line) drawCircle(ink, r, Offset(x, y), style = outline)
            }
            fun rect(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 8f) {
                drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r, r))
                drawRoundRect(ink, Offset(x, y), Size(w, h), CornerRadius(r, r), style = outline)
            }
            fun line(c: Color, x: Float, y: Float, xx: Float, yy: Float, width: Float = 3f) =
                drawLine(c, Offset(x, y), Offset(xx, yy), width, StrokeCap.Round)
            fun star(x: Float, y: Float, r: Float) = shape(yellow, Path().apply {
                for (i in 0 until 10) {
                    val radius = if (i % 2 == 0) r else r * .5f
                    val a = Math.PI * i / 5 - Math.PI / 2
                    val px = x + (radius * cos(a)).toFloat()
                    val py = y + (radius * sin(a)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            })
            /** Mata, pipi, senyum: sama untuk semua tokoh. */
            fun face(x: Float, y: Float, asleep: Boolean = false) {
                if (asleep) {
                    drawArc(ink, 0f, 180f, false, Offset(x - 13f, y - 4f), Size(8f, 6f), style = outline)
                    drawArc(ink, 0f, 180f, false, Offset(x + 5f, y - 4f), Size(8f, 6f), style = outline)
                } else { circle(ink, 3f, x - 9f, y, false); circle(ink, 3f, x + 9f, y, false) }
                circle(Color(0xFFFF9C8F), 3.5f, x - 15f, y + 7f, false); circle(Color(0xFFFF9C8F), 3.5f, x + 15f, y + 7f, false)
                drawArc(ink, 0f, 180f, false, Offset(x - 5f, y + 3f), Size(10f, 7f), style = outline)
            }
            when (kind) {
                "GAME" -> {
                    rect(orange, 8f, 30f, 84f, 48f, 23f)
                    line(cream, 24f, 36f, 40f, 35f, 3f)
                    line(ink, 24f, 54f, 42f, 54f, 7f); line(ink, 33f, 45f, 33f, 63f, 7f)
                    circle(yellow, 6f, 66f, 60f); circle(Color(0xFF7FD8FF), 6f, 77f, 47f)
                    star(50f, 18f, 11f)
                }
                "VIDEO" -> {
                    line(ink, 50f, 26f, 36f, 10f); line(ink, 50f, 26f, 64f, 10f)
                    rect(orange, 9f, 25f, 82f, 58f, 15f)
                    rect(cream, 17f, 33f, 66f, 42f, 10f)
                    shape(Color(0xFFFF6B5E), Path().apply { moveTo(43f, 42f); lineTo(62f, 54f); lineTo(43f, 66f); close() })
                    line(ink, 30f, 90f, 34f, 84f); line(ink, 70f, 90f, 66f, 84f)
                }
                "MUSIK" -> {
                    shape(orange, Path().apply {
                        moveTo(38f, 22f); lineTo(80f, 12f); lineTo(80f, 28f); lineTo(38f, 38f); close()
                    })
                    line(ink, 38f, 24f, 38f, 72f, 5f); line(ink, 80f, 14f, 80f, 62f, 5f)
                    circle(yellow, 13f, 27f, 74f); circle(yellow, 13f, 69f, 64f)
                    line(cream, 21f, 70f, 25f, 67f); line(cream, 63f, 60f, 67f, 57f)
                }
                "KREATIVITAS" -> {
                    circle(cream, 36f, 46f, 52f)
                    circle(Color(0xFFFF6B5E), 7f, 30f, 34f); circle(Color(0xFF4CC38A), 7f, 51f, 28f)
                    circle(Color(0xFF4AA8FF), 7f, 23f, 54f); circle(yellow, 7f, 35f, 72f)
                    line(ink, 52f, 74f, 82f, 28f, 12f); line(orange, 52f, 74f, 82f, 28f, 7f)
                    circle(Color(0xFFFF6B5E), 8f, 84f, 22f)
                }
                "BELAJAR" -> {
                    // Pensil miring dan bintang: beda dari buku milik kategori Baca.
                    shape(orange, Path().apply { moveTo(66f, 12f); lineTo(88f, 34f); lineTo(40f, 82f); lineTo(18f, 60f); close() })
                    shape(Color(0xFFFF9C8F), Path().apply { moveTo(66f, 12f); lineTo(74f, 4f); lineTo(96f, 26f); lineTo(88f, 34f); close() })
                    shape(cream, Path().apply { moveTo(18f, 60f); lineTo(40f, 82f); lineTo(8f, 92f); close() })
                    line(ink, 9f, 91f, 14f, 86f, 6f)
                    line(cream, 34f, 56f, 64f, 26f, 4f)
                    star(24f, 26f, 14f)
                }
                "BACA" -> {
                    shape(orange, Path().apply {
                        moveTo(6f, 28f); lineTo(94f, 28f); lineTo(94f, 84f); quadraticTo(70f, 78f, 50f, 90f)
                        quadraticTo(30f, 78f, 6f, 84f); close()
                    })
                    shape(cream, Path().apply { moveTo(50f, 30f); quadraticTo(32f, 14f, 13f, 21f); lineTo(13f, 74f); quadraticTo(32f, 68f, 50f, 82f); close() })
                    shape(cream, Path().apply { moveTo(50f, 30f); quadraticTo(68f, 14f, 87f, 21f); lineTo(87f, 74f); quadraticTo(68f, 68f, 50f, 82f); close() })
                    for (y in listOf(36f, 48f, 60f)) line(Color(0xFF4AA8FF), 22f, y, 40f, y + 3f)
                    star(69f, 48f, 12f)
                }
                "MOON" -> {
                    val disc = Path().apply { addOval(Rect(12f, 12f, 88f, 88f)) }
                    val cutout = Path().apply { addOval(Rect(48f, 2f, 112f, 66f)) }
                    shape(yellow, Path.combine(PathOperation.Difference, disc, cutout))
                    face(37f, 60f, asleep = true)
                    star(74f, 30f, 12f)
                    circle(cream, 2.5f, 90f, 52f, false); circle(cream, 2f, 56f, 14f, false)
                }
                "LAINNYA" -> {
                    rect(Color(0xFF4AA8FF), 10f, 50f, 38f, 38f, 10f)
                    rect(Color(0xFF4CC38A), 52f, 50f, 38f, 38f, 10f)
                    rect(orange, 31f, 9f, 38f, 38f, 10f)
                    star(50f, 28f, 11f); circle(cream, 8f, 29f, 69f)
                    line(cream, 63f, 69f, 79f, 69f, 6f); line(cream, 71f, 61f, 71f, 77f, 6f)
                }
                "LOCK" -> {
                    drawArc(ink, 180f, 180f, false, Offset(31f, 12f), Size(38f, 52f), style = Stroke(14f))
                    drawArc(cream, 180f, 180f, false, Offset(31f, 12f), Size(38f, 52f), style = Stroke(8f))
                    rect(orange, 16f, 40f, 68f, 50f, 16f)
                    line(cream, 25f, 48f, 40f, 47f)
                    face(50f, 62f)
                }
                else -> {
                    // Beruang astronot: teman dari anak di beranda.
                    circle(Color(0xFFB9C4F0), 45f, 50f, 50f)
                    rect(orange, 1f, 42f, 11f, 20f, 5f); rect(orange, 88f, 42f, 11f, 20f, 5f)
                    circle(Color(0xFFD98C4A), 10f, 26f, 30f); circle(Color(0xFFD98C4A), 10f, 74f, 30f)
                    circle(Color(0xFFFFC27A), 32f, 50f, 54f)
                    drawOval(cream, Offset(37f, 55f), Size(26f, 20f))
                    face(50f, 52f)
                    drawOval(ink, Offset(46f, 52f), Size(8f, 6f))
                    drawArc(cream, 200f, 50f, false, Offset(11f, 11f), Size(78f, 78f), style = Stroke(4f, cap = StrokeCap.Round))
                }
            }
            restore()
        }
    }
}
