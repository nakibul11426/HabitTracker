package com.nakibul.hassan.habitbuilder.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The liquid in a habit's check button. It rises with the progress, and splashes when a tap finishes the habit. */
@Stable
class Liquid(level: Float, done: Boolean) {
    internal val level = Animatable(level)
    internal val solid = Animatable(if (done) 1f else 0f)
    internal val splash = Animatable(1f)

    /** Set by a tap, so that opening another day doesn't splash. */
    var tapped = false

    internal suspend fun rise(to: Float, done: Boolean) = kotlinx.coroutines.coroutineScope {
        val splashes = tapped && done
        tapped = false
        launch { level.animateTo(to, tween(520, easing = FastOutSlowInEasing)) }
        launch { solid.animateTo(if (done) 1f else 0f, tween(320)) }
        if (splashes) {
            splash.snapTo(0f)
            splash.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
        }
    }
}

@Composable
fun rememberLiquid(level: Float, done: Boolean): Liquid {
    val liquid = remember { Liquid(level, done) }
    LaunchedEffect(level, done) { liquid.rise(level, done) }
    return liquid
}

/** Drops around the button and a small bounce. Use it before the button is clipped. */
fun Modifier.liquidSplash(liquid: Liquid, drop: Color) = drawBehind {
    val t = liquid.splash.value
    if (t < 1f) repeat(DROPS) { i ->
        val angle = 2 * PI * i / DROPS - PI / 2
        val far = (18 + 13 * t).dp.toPx()
        drawCircle(if (i % 2 == 0) Orange else drop, (3.4f * (1 - t)).dp.toPx(), center + Offset((cos(angle) * far).toFloat(), (sin(angle) * far).toFloat()))
    }
}.graphicsLayer {
    val pop = 1f + .16f * sin(liquid.splash.value * PI).toFloat()
    scaleX = pop
    scaleY = pop
}

/** Fills a circle. The surface makes waves only while the level moves. */
fun Modifier.liquidFill(liquid: Liquid, empty: Color) = drawBehind {
    val level = liquid.level.value
    if (level <= 0f) return@drawBehind
    val color = lerp(lerp(empty, Orange, .3f), Orange, liquid.solid.value)
    if (level >= 1f && !liquid.level.isRunning) {
        drawCircle(color)
        return@drawBehind
    }
    val wave = (kotlin.math.abs(liquid.level.velocity) * 1.6f).coerceAtMost(3.2f).dp.toPx() * (1 - level * .5f)
    val top = size.height * (1 - level)
    val shift = level * 9f
    val surface = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, top + sin(shift) * wave)
        for (i in 1..16) {
            val x = i / 16f
            lineTo(size.width * x, top + sin(x * 2 * PI.toFloat() + shift) * wave)
        }
        lineTo(size.width, size.height)
        close()
    }
    clipPath(Path().apply { addOval(Rect(Offset.Zero, size)) }) { drawPath(surface, color) }
}

private const val DROPS = 8
