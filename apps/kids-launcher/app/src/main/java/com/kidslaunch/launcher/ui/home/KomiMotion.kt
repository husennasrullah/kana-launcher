package com.kidslaunch.launcher.ui.home

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun komiActive(): Boolean {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return state == Lifecycle.State.RESUMED
}

@Composable
internal fun rememberBreath(active: Boolean): State<Float> {
    val breath = remember { Animatable(0f) }
    LaunchedEffect(active) {
        breath.snapTo(0f)
        while (active && ValueAnimator.areAnimatorsEnabled()) {
            breath.animateTo(1f, tween(1450))
            breath.animateTo(0f, tween(1750))
            delay(650)
        }
    }
    return breath.asState()
}

@Composable
internal fun idleBlink(active: Boolean): Boolean {
    var closed by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        closed = false
        while (active && ValueAnimator.areAnimatorsEnabled()) {
            delay(Random.nextLong(3500, 7200))
            closed = true
            delay(145)
            closed = false
        }
    }
    return closed && active
}

internal fun evolved(stars: Int, gain: Int) =
    gain > 0 && stageFor(stars - gain) != stageFor(stars)

@Composable
internal fun EvolutionStars() {
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (ValueAnimator.areAnimatorsEnabled()) burst.animateTo(1f, tween(1350))
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = burst.value
        if (t <= 0f || t >= 1f) return@Canvas
        val radius = size.minDimension * (.22f + .22f * t)
        repeat(7) { i ->
            val angle = 2 * PI * i / 7
            val origin = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
            val star = Path()
            repeat(10) { j ->
                val a = angle + j * PI / 5 + t
                val r = size.minDimension * (if (j % 2 == 0) .065f else .03f)
                val x = origin.x + r * cos(a).toFloat()
                val y = origin.y + r * sin(a).toFloat()
                if (j == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            drawPath(star, Color(0xFFFFCA28), alpha = 1f - t * t)
        }
    }
}
