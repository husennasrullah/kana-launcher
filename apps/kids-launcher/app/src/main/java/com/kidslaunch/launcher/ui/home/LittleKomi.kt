package com.kidslaunch.launcher.ui.home

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntSize
import com.kidslaunch.launcher.R
import kotlin.math.PI
import kotlin.math.sin

// Joint positions and outlines use the 380 x 380 greeting pose as their coordinate system.
private class KomiParts {
    private fun outline(data: String) = PathParser().parsePathString(data).toPath()
    val left = outline("M0 55 H130 L159 84 Q123 109 111 186 L94 202 H0 Z")
    val right = outline("M251 82 L260 74 H284 V21 H380 V182 H304 Q286 106 252 82 Z")
    val tail = outline("M0 206 H76 L101 264 L127 285 Q94 324 141 360 L139 380 H0 Z")
    val arm = outline("M241 244 Q264 239 268 211 L301 178 H348 V274 H271 Z")
    val body = outline("M145 81 L190 0 H282 V75 H264 L253 86 Q281 99 292 145 Q311 175 298 184 L270 210 Q274 233 249 244 L288 284 H340 V380 H141 L138 359 Q93 332 122 282 L80 271 V207 H106 L112 198 Q96 180 120 128 Q133 96 145 81 Z")
    val lid = outline("M-16 3 Q0 -15 16 3")
}

internal fun gazeAt(x: Float, y: Float) =
    Offset(((x - .5f) * 3).coerceIn(-1f, 1f), ((y - .5f) * 3).coerceIn(-1f, 1f))

@Composable
internal fun LittleKomi(modifier: Modifier, active: Boolean, blink: Boolean, target: Offset) {
    val art = ImageBitmap.imageResource(R.drawable.komi_little)
    val parts = remember { KomiParts() }
    val phase = remember { Animatable(0f) }
    LaunchedEffect(active) {
        phase.snapTo(0f)
        while (active && ValueAnimator.areAnimatorsEnabled()) {
            phase.animateTo(1f, tween(5200, easing = LinearEasing))
            phase.snapTo(0f)
            kotlinx.coroutines.delay(850)
        }
    }
    val gaze by animateOffsetAsState(target, tween(105), label = "Arah mata Komi")
    Canvas(modifier) {
        val cycle = phase.value
        fun wave(t: Float) = sin(2 * PI * t).toFloat()
        val wag = wave(cycle * 3)
        val flick = wave(cycle * 2)
        val hello = (cycle * 3).coerceAtMost(1f)
        val hand = (1f - wave(hello * 3 + .25f)) * 13f
        scale(size.width / 380f, pivot = Offset.Zero) {
            fun piece(path: androidx.compose.ui.graphics.Path) {
                clipPath(path) { drawImage(art, dstSize = IntSize(380, 380)) }
            }
            rotate(12f * wag, Offset(122f, 326f)) { piece(parts.tail) }
            rotate(-8f * flick, Offset(126f, 126f)) { piece(parts.left) }
            rotate(8f * flick, Offset(284f, 113f)) { piece(parts.right) }
            rotate(hand, Offset(263f, 240f)) { piece(parts.arm) }
            piece(parts.body)
            val ink = Color(0xFF131C40)
            fun eye(x: Float, y: Float, width: Float) {
                translate(x, y) {
                    rotate(-17f, Offset.Zero) {
                        drawOval(Color(0xFFFFEDCD), Offset(-width - 2, -25f), Size(width * 2 + 4, 50f))
                        if (blink) {
                            drawPath(parts.lid, ink, style = Stroke(5f))
                        } else {
                            val pupil = Offset(gaze.x * 6, gaze.y * 5)
                            drawOval(ink, pupil - Offset(width, 22f), Size(width * 2, 44f))
                            drawCircle(Color.White, 6f, pupil + Offset(5f, -10f))
                            drawCircle(Color.White, 2.6f, pupil + Offset(-6f, 10f))
                        }
                    }
                }
            }
            eye(177f, 159f, 17f)
            eye(255f, 147f, 15f)
        }
    }
}
