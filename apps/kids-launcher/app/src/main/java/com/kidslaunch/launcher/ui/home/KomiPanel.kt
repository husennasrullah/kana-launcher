package com.kidslaunch.launcher.ui.home

import android.animation.ValueAnimator
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.R
import com.kidslaunch.launcher.ui.theme.KidsColors

internal enum class KomiStage(val stars: Int, val title: String, val art: Int) {
    EGG(0, "Telur Komi", R.drawable.komi_telur),
    BABY(1, "Baby Komi", R.drawable.komi_baby),
    LITTLE(5, "Little Komi", R.drawable.komi_little),
    SUPER(15, "Super Komi", R.drawable.komi_super),
    COSMIC(30, "Cosmic Komi", R.drawable.komi_cosmic)
}

internal enum class Accessory(val id: String, val stars: Int, val title: String, val art: Int) {
    HAT("hat", 3, "Topi penyihir", R.drawable.komi_topi_penyihir),
    GLASSES("glasses", 7, "Kacamata", R.drawable.komi_kacamata),
    PACK("pack", 10, "Ransel astronot", R.drawable.komi_ransel_astronot),
    CAPE("cape", 14, "Jubah superhero", R.drawable.komi_jubah_superhero),
    CROWN("crown", 20, "Mahkota", R.drawable.komi_mahkota)
}

internal fun stageFor(stars: Int) = KomiStage.values().last { it.stars <= stars.coerceAtLeast(0) }
internal fun equipped(stars: Int, id: String) =
    Accessory.values().find { it.id == id && it.stars <= stars }

// Percentages of the full portrait, including the space above the character.
private data class HeadFit(
    val x: Float, val y: Float, val lenses: Float, val tilt: Float,
    val brimX: Float, val brimY: Float, val hat: Float,
)

private fun headFit(stage: KomiStage, jumping: Boolean, blink: Boolean, happy: Boolean) = when (stage) {
    KomiStage.BABY -> HeadFit(54.3f, 47.8f, 49f, -8f, 51f, 33f, 46f)
    KomiStage.SUPER -> HeadFit(55.3f, 47.3f, 34f, -6f, 53f, 36f, 41f)
    KomiStage.COSMIC -> HeadFit(52f, 49.9f, 28f, -9f, 50f, 39f, 36f)
    else -> when {
        jumping -> HeadFit(54.5f, 49.5f, 41f, -10f, 53f, 37f, 47f)
        blink -> HeadFit(55f, 52f, 42f, -6f, 53f, 37f, 47f)
        happy -> HeadFit(55f, 50.9f, 42f, -8f, 53f, 37f, 47f)
        else -> HeadFit(55.5f, 51.2f, 41.5f, -9f, 53f, 37f, 47f)
    }
}

@Composable
private fun KomiPortrait(stage: KomiStage, item: Accessory?, happy: Boolean, reaction: Int, visible: Boolean = true, gaze: Offset = Offset.Zero) {
    val active = komiActive() && visible
    val breath = rememberBreath(active && stage != KomiStage.EGG)
    val blinking = idleBlink(active && stage == KomiStage.LITTLE)
    val flight = remember { Animatable(0f) }
    LaunchedEffect(reaction) {
        flight.snapTo(0f)
        if (reaction > 0 && ValueAnimator.areAnimatorsEnabled()) {
            flight.animateTo(1f, tween(680, easing = LinearEasing))
        }
    }
    val progress = flight.value
    val jumping = progress in 0.18f..0.79f
    val blink = progress in 0.01f..0.17f || progress in 0.8f..0.93f
    BoxWithConstraints(Modifier.aspectRatio(1f).graphicsLayer {
        val inhale = breath.value
        scaleY = 1f + .028f * inhale
        scaleX = 1f + .012f * inhale
        val t = ((progress - .18f) / .61f).coerceIn(0f, 1f)
        val height = 4f * t * (1f - t)
        translationY = -size.height * (.105f * height + .014f * inhale)
        rotationZ = if (stage == KomiStage.EGG) 12f * kotlin.math.sin(progress * 12.56637f)
            else 8f * height * (2f * t - 1f)
    }) {
        val unit = maxWidth / 100
        fun layer(width: Int, x: Int, y: Int) =
            Modifier.offset(unit * x, unit * y).size(unit * width)
        if (item == Accessory.CAPE || item == Accessory.PACK) {
            Image(painterResource(item.art), null, if (item == Accessory.CAPE)
                layer(62, 0, 38) else layer(45, 55, 46))
        }
        val art = when {
            stage != KomiStage.LITTLE -> stage.art
            jumping -> R.drawable.komi_melompat
            blink || blinking -> R.drawable.komi_berkedip
            happy -> R.drawable.komi_bahagia
            else -> stage.art
        }
        if (stage == KomiStage.LITTLE && !jumping && !blink && !happy) {
            LittleKomi(layer(80, 10, 19), active, blinking, gaze)
        } else {
            Image(painterResource(art), item?.title, layer(80, 10, 19))
        }
        if (item == Accessory.HAT || item == Accessory.CROWN || item == Accessory.GLASSES) {
            val fit = headFit(stage, jumping, blink || blinking, happy)
            val glasses = item == Accessory.GLASSES
            val width = if (glasses) fit.lenses else fit.hat
            val x = if (glasses) fit.x else fit.brimX
            val y = if (glasses) fit.y else fit.brimY
            // Rotate around the bridge or brim so the anchor stays on the face.
            val anchor = if (glasses) .51f else .78f
            Image(painterResource(item.art), item.title,
                Modifier.offset(unit * (x - width / 2), unit * (y - anchor * width))
                    .size(unit * width).graphicsLayer {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, anchor)
                        rotationZ = fit.tilt
                    })
        }
    }
}

@Composable
internal fun KomiPanel(stars: Int, id: String, onWear: (String) -> Unit, consumeStars: suspend (Int) -> Int) {
    var reaction by remember { mutableIntStateOf(0) }
    var reward by remember(stars) { mutableIntStateOf(0) }
    val active = komiActive()
    var open by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var greeted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(active, open) {
        message = ""
        if (!active || open) return@LaunchedEffect
        if (!greeted) {
            greeted = true
            message = "Hai, teman kecil!"
            delay(2400)
            message = ""
        }
        val encouragement = listOf("Pelan-pelan saja, ya!", "Kamu bisa!", "Yuk, regangkan badan!")
        var index = 0
        while (true) {
            delay(60000)
            message = encouragement[index]
            index = (index + 1) % encouragement.size
            delay(3500)
            message = ""
        }
    }
    LaunchedEffect(stars, active) {
        reward = 0
        if (!active) return@LaunchedEffect
        val gain = try { consumeStars(stars) } catch (_: java.io.IOException) { 0 }
        if (gain > 0) {
            reward = gain
            reaction++
            delay(2400)
            reward = 0
        }
    }
    val stage = stageFor(stars)
    val worn = equipped(stars, id)
    val next = KomiStage.values().find { it.stars > stars }
    val levelUp = evolved(stars, reward)
    val feedback = when {
        levelUp -> "★ Komi berevolusi!"
        reward > 0 -> "+$reward ★ · Hebat!"
        else -> message
    }
    Surface(onClick = { reward = 0; open = true }, color = KidsColors.Primary.copy(alpha = .12f),
        shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp)) {
                KomiPortrait(stage, worn, false, reaction, visible = !open)
                if (levelUp && !open) key(stars) { EvolutionStars() }
            }
            Column(Modifier.weight(1f).padding(8.dp)) {
                Text(feedback.ifEmpty { stage.title }, color = KidsColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text("★ $stars · Lihat koleksi",
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = KidsColors.TextPrimary)
            }
        }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stage.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                var taps by remember { mutableIntStateOf(0) }
                val initialReaction = remember { reaction }
                var greeting by remember { mutableStateOf(false) }
                LaunchedEffect(taps) {
                    if (taps > 0) {
                        greeting = true
                        delay(1200)
                        greeting = false
                    }
                }
                var gaze by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.size(184.dp).pointerInput(stage) {
                    if (stage != KomiStage.LITTLE) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        try {
                            var finger = down
                            while (finger.pressed) {
                                gaze = gazeAt(finger.position.x / size.width, finger.position.y / size.height)
                                finger = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            }
                        } finally {
                            gaze = Offset.Zero
                        }
                    }
                }.clickable(onClickLabel = "Ajak Komi bermain") { taps++ }) {
                    KomiPortrait(stage, worn, greeting, taps + reaction - initialReaction, gaze = gaze)
                    if (levelUp) key(stars) { EvolutionStars() }
                }
                Text(if (reward > 0) feedback else if (greeting) "Komi senang! ★" else if (stage == KomiStage.LITTLE) "Sentuh dan geser jarimu" else "Ketuk Komi untuk bermain", style = MaterialTheme.typography.labelLarge)
                Text(next?.let { "Butuh ${it.stars - stars} ★ lagi untuk ${it.title}" } ?: "★ $stars · Komi sudah mencapai tahap terakhir!")
                Accessory.values().forEach { item ->
                    val active = worn == item
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = stars >= item.stars,
                        onClick = { taps++; onWear(if (active) "" else item.id) },
                    ) {
                        Image(painterResource(item.art), null, Modifier.size(40.dp))
                        Text(item.title, Modifier.weight(1f).padding(horizontal = 8.dp))
                        Text(when {
                            active -> "Lepas"
                            stars < item.stars -> "${item.stars} ★"
                            else -> "Pakai"
                        })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Tutup") } },
    )
}
