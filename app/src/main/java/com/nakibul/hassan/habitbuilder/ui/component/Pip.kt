package com.nakibul.hassan.habitbuilder.ui.component

import android.animation.ValueAnimator
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.delay

// Pip is drawn on a board of this size, then scaled.
private const val W = 200f
private const val H = 250f

private val Rim = Color(0xFFFF8C4A)
private val Shade = Color(0xFFE25A10)
private val Foot = Color(0xFFC94E0C)
private val Cheek = Color(0xFFFFB58F)
private val LeafDark = Color(0xFF2E8F74)
private val Leaf = Color(0xFF3FAE8C)
private val LeafLight = Color(0xFF5CC9A6)
private val Petal = Color(0xFFB9A9FA)
private val Sleep = Color(0xFF8674E6)

private fun path(data: String) = PathParser().parsePathString(data).toPath()
private val Pot = path("M40 118H160L147 200Q144 216 128 216H72Q56 216 53 200Z")
private val PotShade = path("M40 118H160L158 131Q100 142 42 131Z")
private val LeafShape = path("M0 0C-16 -12 -16 -36 0 -50C16 -36 16 -12 0 0Z")
private val SeedShape = path("M100 100q-2 -10 5 -14")
private val BudShape = path("M100 50c-15 -4 -17 -24 0 -36c17 12 15 32 0 36z")
private val ArmDownLeft = path("M42 160q-14 8 -12 24")
private val ArmDownRight = path("M158 160q14 8 12 24")
private val ArmUpLeft = path("M42 158q-22 -8 -24 -34")
private val ArmUpRight = path("M158 158q22 -8 24 -34")
private val HappyEye = path("M-9 3q9 -13 18 0")
private val SleepyEye = path("M-9 0q9 8 18 0")
private val Smile = path("M90 174q10 11 20 0")
private val Laugh = path("M87 172h26q-1 19 -13 19t-13 -19z")
private val Tongue = path("M93 185q7 -6 14 0q-3 6 -7 6t-7 -6z")
private val Unsure = path("M92 178q8 -6 16 0")
private val Letter = path("M0 0H12L0 14H12")

/** Values that change while Pip moves. The defaults are Pip standing still. */
private class Move(val wave: Float = 0f, val eyes: Float = 1f, val sway: Float = 0f)

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round)

private fun DrawScope.leaf(x: Float, y: Float, angle: Float, size: Float, color: Color) = withTransform({
    translate(x, y)
    rotate(angle, Offset.Zero)
    scale(size, size, Offset.Zero)
}) {
    drawPath(LeafShape, color)
    drawLine(Color.White.copy(alpha = .45f), Offset(0f, -4f), Offset(0f, -36f), 2.5f, StrokeCap.Round)
}

private fun DrawScope.stem(top: Float) = drawLine(LeafDark, Offset(100f, 104f), Offset(100f, top), 7f, StrokeCap.Round)

private fun DrawScope.plant(growth: Growth) {
    when (growth) {
        Growth.SEED -> drawPath(SeedShape, Leaf, style = line(8f))
        Growth.SPROUT -> {
            stem(80f); leaf(100f, 84f, -48f, .8f, Leaf); leaf(100f, 84f, 48f, .8f, LeafLight)
        }
        Growth.LEAVES -> {
            stem(56f); leaf(100f, 92f, -68f, .72f, LeafDark); leaf(100f, 88f, 66f, .72f, Leaf)
            leaf(100f, 62f, -38f, .85f, Leaf); leaf(100f, 62f, 38f, .85f, LeafLight)
        }
        Growth.BUD -> {
            stem(46f); leaf(100f, 90f, -66f, .85f, LeafDark); leaf(100f, 84f, 64f, .85f, Leaf); leaf(100f, 64f, -52f, .7f, LeafLight)
            drawPath(BudShape, Petal)
        }
        Growth.FLOWER -> {
            stem(48f); leaf(100f, 92f, -68f, .9f, LeafDark); leaf(100f, 86f, 66f, .9f, Leaf)
            repeat(6) { i -> rotate(i * 60f, Offset(100f, 34f)) { drawOval(Petal, Offset(89f, 2f), Size(22f, 30f)) } }
            drawCircle(Color(0xFFFFD84D), 11f, Offset(100f, 34f))
        }
    }
}

private fun DrawScope.eye(x: Float, mood: Mood, open: Float) = translate(x, 158f) {
    when (mood) {
        Mood.HAPPY, Mood.PARTY -> drawPath(HappyEye, Ink, style = line(5f))
        Mood.SLEEPY -> drawPath(SleepyEye, Ink, style = line(4.5f))
        else -> scale(1f, open.coerceAtLeast(.12f), Offset.Zero) {
            drawOval(Ink, Offset(-7.5f, -9.5f), Size(15f, 19f))
            drawCircle(Color.White, 2.8f, Offset(2.5f, -3.5f))
        }
    }
}

private fun DrawScope.pip(mood: Mood, growth: Growth, move: Move) {
    val fit = minOf(size.width / W, size.height / H)
    withTransform({
        translate((size.width - W * fit) / 2, (size.height - H * fit) / 2)
        scale(fit, fit, Offset.Zero)
        translate(0f, 12f)
    }) {
        rotate(move.sway, Offset(100f, 104f)) { plant(growth) }
        val both = mood == Mood.PARTY
        val arm = line(10f)
        if (both) rotate(-move.wave, Offset(42f, 158f)) { drawPath(ArmUpLeft, Shade, style = arm) } else drawPath(ArmDownLeft, Shade, style = arm)
        if (both || mood == Mood.HELLO) rotate(move.wave, Offset(158f, 158f)) { drawPath(ArmUpRight, Shade, style = arm) }
        else drawPath(ArmDownRight, Shade, style = arm)
        listOf(80f, 120f).forEach { drawLine(Foot, Offset(it, 214f), Offset(it, 224f), 14f, StrokeCap.Round) }
        drawPath(Pot, Orange)
        drawPath(PotShade, Shade.copy(alpha = .55f))
        drawRoundRect(Rim, Offset(30f, 96f), Size(140f, 30f), CornerRadius(14f))
        drawRoundRect(Color.White.copy(alpha = .4f), Offset(42f, 102f), Size(52f, 7f), CornerRadius(3.5f))
        eye(76f, mood, move.eyes)
        eye(124f, mood, move.eyes)
        listOf(53f, 129f).forEach { drawOval(Cheek, Offset(it, 170f), Size(18f, 12f)) }
        when (mood) {
            Mood.PARTY -> { drawPath(Laugh, Ink); drawPath(Tongue, Color(0xFFFF8E8E)) }
            Mood.SLEEPY -> drawOval(Ink, Offset(95.5f, 172.5f), Size(9f, 11f))
            Mood.AGAIN -> drawPath(Unsure, Ink, style = line(4.5f))
            else -> drawPath(Smile, Ink, style = line(4.5f))
        }
        if (mood == Mood.SLEEPY) {
            translate(150f, 72f) { drawPath(Letter, Sleep, style = line(4f)) }
            translate(170f, 40f) { scale(1.4f, 1.4f, Offset.Zero) { drawPath(Letter, Sleep, style = line(3.4f)) } }
        }
    }
}

/**
 * The guide. It waves when it arrives, blinks now and then, and jumps when [cheer] changes.
 * It stands still when animations are turned off on the phone. Decorative: put the words next to it.
 */
@Composable
fun Pip(mood: Mood, growth: Growth, height: Dp, modifier: Modifier = Modifier, cheer: Any? = null) {
    val wave = remember { Animatable(0f) }
    val eyes = remember { Animatable(1f) }
    val jump = remember { Animatable(0f) }
    val first = remember { arrayOf(cheer) }
    val moves = remember { ValueAnimator.areAnimatorsEnabled() }
    LaunchedEffect(mood) {
        if (!moves || (mood != Mood.HELLO && mood != Mood.PARTY)) return@LaunchedEffect wave.snapTo(0f)
        repeat(3) {
            wave.animateTo(16f, tween(240, easing = FastOutSlowInEasing))
            wave.animateTo(-10f, tween(240, easing = FastOutSlowInEasing))
        }
        wave.animateTo(0f, tween(200))
    }
    LaunchedEffect(Unit) {
        while (moves) {
            delay(3_800)
            eyes.animateTo(0f, tween(90))
            eyes.animateTo(1f, tween(120))
        }
    }
    LaunchedEffect(cheer) {
        if (!moves || first[0] == cheer) return@LaunchedEffect
        first[0] = cheer
        repeat(2) {
            jump.animateTo(1f, tween(170, easing = LinearOutSlowInEasing))
            jump.animateTo(0f, tween(190, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier.height(height).aspectRatio(W / H)) {
        translate(top = -jump.value * size.height * .07f) { pip(mood, growth, Move(wave.value, eyes.value, wave.value * .25f + jump.value * 5f)) }
    }
}

/** Pip as a picture, for places outside the app such as notifications. */
fun pipBitmap(mood: Mood, growth: Growth, side: Int = 256): Bitmap {
    val image = ImageBitmap(side, side)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), side.toFloat())) { pip(mood, growth, Move()) }
    return image.asAndroidBitmap()
}
