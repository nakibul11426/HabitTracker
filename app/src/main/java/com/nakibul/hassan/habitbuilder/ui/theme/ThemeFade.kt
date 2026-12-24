package com.nakibul.hassan.habitbuilder.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.CancellationException

/** How long the change between light and dark takes. */
const val THEME_FADE_MILLIS = 400

/** One window, or part of one, that fades. [old] is a picture of how it looked before the change. */
private class Pane(val layer: GraphicsLayer) {
    var old by mutableStateOf<ImageBitmap?>(null)
}

/**
 * Fades between light and dark. A picture of the old theme fades out over the new one, so the screen is built only
 * once. Animating every colour would build it again for each frame, which is not smooth on slower phones.
 */
@Stable
internal class ThemeFade(dark: Boolean) {
    /** The theme on the screen. It follows the chosen one as soon as the pictures are taken. */
    var dark by mutableStateOf(dark)
        private set
    private val panes = mutableListOf<Pane>()
    private val strength = Animatable(0f)

    suspend fun change(to: Boolean) {
        if (to == dark) return
        if (ValueAnimator.areAnimatorsEnabled()) {
            val pictures = panes.map { it to pictureOf(it) }
            strength.snapTo(1f)
            pictures.forEach { (pane, picture) -> pane.old = picture }
        }
        dark = to
        // Building the screen in new colours is the slow part. Do it while the old picture still covers everything.
        repeat(2) { withFrameNanos { } }
        strength.animateTo(0f, tween(THEME_FADE_MILLIS, easing = FastOutSlowInEasing))
        panes.forEach { it.old = null }
    }

    /** Without a picture the theme still changes, only not softly. */
    private suspend fun pictureOf(pane: Pane): ImageBitmap? = try {
        if (pane.layer.size.width > 0 && pane.layer.size.height > 0) pane.layer.toImageBitmap() else null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    @Composable
    fun modifier(): Modifier {
        val layer = rememberGraphicsLayer()
        val pane = remember(layer) { Pane(layer) }
        DisposableEffect(pane) {
            panes += pane
            onDispose { panes -= pane }
        }
        return Modifier.drawWithContent {
            // The old picture is part of the layer, so a second change halfway starts from what is on the screen.
            layer.record {
                this@drawWithContent.drawContent()
                pane.old?.let { drawImage(it, alpha = strength.value) }
            }
            drawLayer(layer)
        }
    }
}

internal val LocalThemeFade = staticCompositionLocalOf<ThemeFade?> { null }

/** For the content of another window, such as a sheet, which the main screen's fade doesn't reach. */
@Composable
fun Modifier.themeFade(): Modifier = LocalThemeFade.current?.let { then(it.modifier()) } ?: this

@Composable
internal fun rememberThemeFade(dark: Boolean): ThemeFade {
    val fade = remember { ThemeFade(dark) }
    LaunchedEffect(dark) { fade.change(dark) }
    return fade
}
