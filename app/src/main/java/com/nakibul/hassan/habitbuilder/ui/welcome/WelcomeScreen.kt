package com.nakibul.hassan.habitbuilder.ui.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.Pip
import com.nakibul.hassan.habitbuilder.ui.component.RadioMark
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.habitform.presetNamed
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import com.nakibul.hassan.habitbuilder.ui.theme.Tone
import kotlinx.coroutines.launch

private const val PAGES = 3
private val Ideas = listOf("Prayer", "Walk", "Drink water", "Sleep on time", "Family time").mapNotNull(::presetNamed)

/** Pip says hello, explains the app and helps to pick the first habit. Shown once when the app is new. */
@Composable
fun WelcomeScreen(onDone: () -> Unit, viewModel: WelcomeViewModel = hiltViewModel()) {
    val c = HabitTheme.colors
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val last = pager.currentPage == PAGES - 1
    val finish = { name: String? ->
        viewModel.finish(name?.let(::presetNamed))
        onDone()
    }
    BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> GuidePage("Hi, I’m Pip!", Mood.HELLO, Growth.SPROUT, 230.dp) {
                        Line("I’ll help you build small habits, one day at a time.")
                    }
                    1 -> GuidePage("Keep a habit, and I grow", Mood.HAPPY, Growth.LEAVES, 170.dp) {
                        Help(AppIcons.Check, c.peach, "One tap", "Mark a habit when it’s done")
                        Help(AppIcons.Flame, c.yellow, "Watch us grow", "Days off never break your streak")
                        Help(AppIcons.BellRinging, c.violet, "Reminders that care", "Important ones wait until it’s done")
                    }
                    else -> GuidePage("What would you like to do more of?", Mood.HELLO, Growth.SPROUT, 130.dp) {
                        Ideas.forEach { p ->
                            val on = p.name == picked
                            CardRow(
                                habitIcon(p.icon), habitTone(p.icon), p.name, p.intro,
                                Modifier.border(2.dp, if (on) Orange else Color.Transparent, CardShape).semantics { selected = on },
                                onClick = { picked = if (on) null else p.name }, trailing = { RadioMark(on) },
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.padding(vertical = 14.dp).clearAndSetSemantics { contentDescription = "Page ${pager.currentPage + 1} of $PAGES" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(PAGES) { i ->
                    val on = i == pager.currentPage
                    val width: Dp by animateDpAsState(if (on) 26.dp else 8.dp, label = "dot")
                    val color by animateColorAsState(if (on) Orange else c.switchOff, label = "dot colour")
                    Box(Modifier.size(width, 8.dp).background(color, CircleShape))
                }
            }
            PillButton(
                if (!last) "Next" else picked?.let { "Start with $it" } ?: "Pick one to start",
                { if (last) finish(picked) else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), enabled = !last || picked != null,
            )
            Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                TextButton({ finish(null) }) {
                    Text(if (last) "I’ll choose later" else "Skip", style = MaterialTheme.typography.labelLarge, color = c.text)
                }
            }
        }
    }
}

@Composable
private fun GuidePage(says: String, mood: Mood, growth: Growth, pip: Dp, content: @Composable ColumnScope.() -> Unit) {
    val c = HabitTheme.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 40.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            says,
            Modifier.widthIn(max = 420.dp)
                .drawBehind {
                    val s = 16.dp.toPx()
                    rotate(45f, Offset(size.width / 2, size.height)) { drawRect(c.card, Offset(size.width / 2 - s / 2, size.height - s / 2), Size(s, s)) }
                }
                .background(c.card, RoundedCornerShape(24.dp)).padding(horizontal = 24.dp, vertical = 16.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall, color = c.text, textAlign = TextAlign.Center,
        )
        Pip(mood, growth, pip, Modifier.padding(top = 10.dp, bottom = 10.dp))
        content()
    }
}

@Composable
private fun Line(text: String) = Text(
    text, Modifier.widthIn(max = 320.dp).padding(top = 6.dp),
    style = MaterialTheme.typography.bodyLarge, color = HabitTheme.colors.muted, textAlign = TextAlign.Center,
)

@Composable
private fun Help(
    icon: ImageVector, tone: Tone, title: String, text: String,
) = CardRow(icon, tone, title, text, trailing = {})
