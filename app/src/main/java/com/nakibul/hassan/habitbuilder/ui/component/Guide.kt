package com.nakibul.hassan.habitbuilder.ui.component

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.nakibul.hassan.habitbuilder.domain.Celebration
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.domain.Say
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlin.math.PI
import kotlin.math.sin

/** Pip with a speech bubble. The cross calls [onHide]. An [action] is a button under the words. */
@Composable
fun GuideRow(
    say: Say, growth: Growth, cheer: Any?, onHide: () -> Unit, modifier: Modifier = Modifier,
    hideLabel: String = "Hide Pip", action: String? = null, onAction: () -> Unit = {},
) {
    val c = HabitTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Pip(say.mood, growth, 104.dp, cheer = cheer)
        Row(
            Modifier.weight(1f)
                .drawBehind {
                    val s = 14.dp.toPx()
                    rotate(45f, Offset(0f, size.height / 2)) { drawRect(c.card, Offset(-s / 2, size.height / 2 - s / 2), Size(s, s)) }
                }
                .background(c.card, RoundedCornerShape(20.dp)).padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(top = 14.dp, bottom = if (action == null) 14.dp else 2.dp)) {
                Text(
                    say.text, Modifier.semantics { contentDescription = "Pip says: ${say.text}" },
                    style = MaterialTheme.typography.titleSmall, color = c.text,
                )
                if (action != null) TextButton(onAction, contentPadding = PaddingValues(0.dp)) {
                    Text(action, style = MaterialTheme.typography.labelLarge, color = c.streak)
                }
            }
            CircleButton(AppIcons.Close, hideLabel, onHide, size = 48.dp, iconSize = 14.dp, container = Color.Transparent, content = c.muted)
        }
    }
}

/** A small full-screen party for the last habit of the day. */
@Composable
fun CelebrationDialog(party: Celebration, onClose: () -> Unit) {
    val c = HabitTheme.colors
    var cheer by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { cheer = 1 }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // The party has its own window, so the clock and battery need their colour set again.
        val view = LocalView.current
        val light = c.background.luminance() > .5f
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { w ->
                WindowCompat.getInsetsController(w, view).run { isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light }
            }
        }
        Box(Modifier.fillMaxSize().background(c.background)) {
            Confetti()
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = ScreenPadding).padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Pip(Mood.PARTY, party.growth, 240.dp, cheer = cheer)
                    Spacer(Modifier.height(20.dp))
                    SectionTitle("All done today!", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        party.text, Modifier.widthIn(max = 320.dp).padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyLarge, color = c.muted, textAlign = TextAlign.Center,
                    )
                    if (party.streak > 1) Text(
                        "${party.streak}-day streak",
                        Modifier.padding(top = 18.dp).background(c.streakBand, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleSmall, color = c.streak,
                    )
                }
                PillButton("Nice!", onClose, Modifier.fillMaxWidth())
            }
        }
    }
}

private val Colours = listOf(Orange, Color(0xFF8674E6), Color(0xFF3FAE8C), Color(0xFFFFD84D))

/** Falls once. Not shown when animations are turned off on the phone. */
@Composable
private fun Confetti() {
    if (!remember { ValueAnimator.areAnimatorsEnabled() }) return
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(3_400, easing = LinearEasing)) }
    Canvas(Modifier.fillMaxSize()) {
        val t = fall.value
        if (t == 1f) return@Canvas
        val bit = Size(8.dp.toPx(), 14.dp.toPx())
        repeat(44) { i ->
            val lane = (i * 61 % 100) / 100f
            val speed = 1.2f + (i * 37 % 50) / 100f
            val x = lane * size.width + sin(t * 2 * PI.toFloat() + i) * 16.dp.toPx()
            val y = t * speed * size.height * 1.15f - (i * 29 % 40) / 100f * size.height - bit.height
            rotate(i * 47f + t * 540f, Offset(x + bit.width / 2, y + bit.height / 2)) {
                drawRoundRect(Colours[i % Colours.size], Offset(x, y), bit, CornerRadius(3.dp.toPx()))
            }
        }
    }
}
