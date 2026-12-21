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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.theme.KidsColors

val KidsFieldShape = BrandShapes.small

@Composable
fun kidsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KidsColors.Primary,
    unfocusedBorderColor = Color(0xFF7183A5),
    focusedContainerColor = KidsColors.Background,
    unfocusedContainerColor = KidsColors.Background,
)

@Composable
fun KidsButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Button(onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 58.dp),
        colors = ButtonDefaults.buttonColors(containerColor = KidsColors.Primary),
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
    Box(modifier.background(Brush.verticalGradient(listOf(KidsColors.Background, KidsColors.TileBg, KidsColors.NightTop)))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Quiet cloud silhouettes and rolling hills keep the background playful.
            fun cloud(x: Float, y: Float, r: Float) {
                val c = Color(0xFF6981AF).copy(alpha = .24f)
                drawCircle(c, r, Offset(x, y))
                drawCircle(c, r * .75f, Offset(x - r, y + r * .25f))
                drawCircle(c, r * .8f, Offset(x + r, y + r * .25f))
            }
            cloud(w * .08f, h * .23f, w * .09f)
            cloud(w * .92f, h * .41f, w * .1f)
            val hill = Path().apply {
                moveTo(0f, h * .81f)
                cubicTo(w * .35f, h * .70f, w * .52f, h * .93f, w, h * .77f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(hill, KidsColors.NightTop.copy(alpha = .6f))
            for (i in 0..25) {
                val x = ((i * 137 + 31) % 997) / 997f * w
                val y = ((i * 211 + 57) % 991) / 991f * h
                drawCircle(Color(0xFFC7D6F4).copy(alpha = .35f), if(i % 4 == 0) 2.dp.toPx() else 1.dp.toPx(), Offset(x, y))
            }
        }
        content()
    }
}

/** Small vector illustrations, drawn in a 100 × 100 coordinate space. */
@Composable
fun PlayIllustration(kind: String, modifier: Modifier = Modifier) {
    Canvas(modifier.size(92.dp)) {
        val scale = size.minDimension / 100f
        with(drawContext.canvas) {
            save()
            scale(scale, scale)
            val ink = BrandColors.Navy
            val white = BrandColors.Cream
            fun circle(c: Color, r: Float, x: Float, y: Float) {
                drawCircle(c, r, Offset(x, y))
                if (c != ink && c.alpha >= .9f && r > 6f) drawCircle(ink, r, Offset(x, y), style = Stroke(1.4f))
            }
            fun rect(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 8f) {
                drawRoundRect(c, Offset(x,y), Size(w,h), androidx.compose.ui.geometry.CornerRadius(r,r))
                drawRoundRect(ink, Offset(x,y), Size(w,h), androidx.compose.ui.geometry.CornerRadius(r,r), style = Stroke(1.4f))
            }
            fun line(c: Color, x: Float, y: Float, xx: Float, yy: Float, width: Float = 4f) =
                drawLine(c, Offset(x,y), Offset(xx,yy), width, androidx.compose.ui.graphics.StrokeCap.Round)
            circle(white.copy(alpha=.35f), 43f, 50f, 51f)
            when(kind) {
                "GAME" -> {
                    rect(Color(0xFFD27528), 10f, 30f, 80f, 48f, 21f)
                    rect(Color(0xFFFFB665), 15f, 31f, 70f, 36f, 16f)
                    line(white, 25f,49f,43f,49f,5f); line(white,34f,40f,34f,58f,5f)
                    circle(Color(0xFFFFD879),5f,68f,44f); circle(Color(0xFFFF9EBB),5f,78f,55f)
                }
                "VIDEO" -> {
                    rect(Color(0xFFBA6740), 11f,24f,78f,57f,15f)
                    rect(Color(0xFFFFC98E), 16f,28f,68f,44f,11f)
                    val p=Path().apply { moveTo(43f,39f); lineTo(64f,51f); lineTo(43f,64f); close() }
                    drawPath(p,white)
                    line(ink,38f,87f,62f,87f)
                }
                "MUSIK" -> {
                    drawArc(Color(0xFF49617F),180f,180f,false,Offset(17f,15f),Size(66f,73f),style=Stroke(10f))
                    rect(Color(0xFF96AAC7),12f,46f,20f,34f,9f)
                    rect(Color(0xFF96AAC7),68f,46f,20f,34f,9f)
                    line(ink,51f,42f,51f,66f); circle(ink,6f,45f,67f)
                }
                "KREATIVITAS" -> {
                    circle(Color(0xFFFFF0CF),34f,48f,51f)
                    circle(Color(0xFFED9B56),7f,33f,33f); circle(Color(0xFF9AB8A4),7f,56f,28f)
                    circle(Color(0xFF879FBE),7f,72f,43f); circle(Color(0xFFFFC660),7f,27f,57f)
                    line(ink,52f,79f,80f,25f,7f); circle(Color(0xFFED9B56),7f,80f,23f)
                }
                "BELAJAR", "BACA" -> {
                    val p=Path().apply { moveTo(12f,26f); quadraticTo(32f,18f,50f,30f); quadraticTo(70f,18f,88f,26f); lineTo(88f,77f); quadraticTo(69f,69f,50f,82f); quadraticTo(30f,69f,12f,77f); close() }
                    drawPath(p,if(kind=="BELAJAR") Color(0xFF91A6C2) else Color(0xFF91AF9D))
                    line(white,50f,33f,50f,74f,3f)
                    for(y in listOf(40f,50f,60f)) { line(white.copy(alpha=.8f),23f,y,39f,y-1f,3f); line(white.copy(alpha=.8f),61f,y-1f,77f,y,3f) }
                }
                "MOON" -> {
                    val moon = Path().apply { addOval(Rect(15f, 15f, 81f, 81f)) }
                    val cutout = Path().apply { addOval(Rect(35f, 5f, 93f, 63f)) }
                    drawPath(Path.combine(PathOperation.Difference, moon, cutout), Color(0xFFFFD98C))
                    circle(white,3f,16f,22f); circle(white,2f,81f,77f)
                }
                "LAINNYA" -> {
                    rect(Color(0xFF8EA3C0), 13f, 43f, 36f, 37f, 9f)
                    rect(Color(0xFF91AF9D), 52f, 43f, 36f, 37f, 9f)
                    rect(Color(0xFFFFBC6E), 33f, 5f, 36f, 36f, 9f)
                    circle(white, 6f, 31f, 61f)
                    line(white, 62f, 61f, 78f, 61f)
                    line(white, 70f, 53f, 70f, 69f)
                    line(white, 45f, 23f, 57f, 23f)
                }
                "LOCK" -> {
                    drawArc(Color(0xFF49617F),180f,180f,false,Offset(31f,13f),Size(38f,52f),style=Stroke(8f))
                    rect(Color(0xFF96AAC7),21f,39f,58f,46f,13f)
                    circle(white,6f,50f,58f); line(white,50f,60f,50f,69f)
                }
                else -> {
                    // Friendly bear mascot: ears, muzzle and rosy cheeks.
                    circle(Color(0xFFD59961),15f,24f,27f); circle(Color(0xFFD59961),15f,76f,27f)
                    circle(Color(0xFFFFD39A),36f,50f,51f)
                    circle(Color(0xFFFFE8C8),18f,50f,65f)
                    circle(ink,3f,36f,47f); circle(ink,3f,64f,47f)
                    circle(Color(0xFFF39D9D),7f,27f,59f); circle(Color(0xFFF39D9D),7f,73f,59f)
                    circle(ink,4f,50f,60f)
                    drawArc(ink,0f,180f,false,Offset(42f,62f),Size(16f,12f),style=Stroke(2.5f))
                }
            }
            restore()
        }
    }
}
