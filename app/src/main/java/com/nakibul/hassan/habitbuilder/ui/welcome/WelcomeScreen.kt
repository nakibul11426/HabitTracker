package com.nakibul.hassan.habitbuilder.ui.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.Badge
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.launch

private class Page(val title: String, val text: String, val picture: @Composable BoxScope.() -> Unit)

private val Pages = listOf(
    Page("Small habits,\nbig change", "Pick from ready-made habits like prayer, sleep, a walk or time with family. Or create your own.") {
        Rings(AppIcons.Check)
        Bubble("pray", "Prayer", Modifier.align(Alignment.TopStart).padding(top = 18.dp))
        Bubble("walk", "Walk", Modifier.align(Alignment.TopEnd).padding(top = 64.dp))
        Bubble("bed", "Sleep on time", Modifier.align(Alignment.BottomStart).padding(bottom = 46.dp))
        Bubble("family", "Family time", Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp))
    },
    Page("Watch your\nstreak grow", "One tap marks a habit done. Your calendar shows every good day, and days off never break your streak.") {
        Rings(AppIcons.Flame)
        Week(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
    },
    Page("Reminders that\ncare", "Get a nudge at the right time. For important habits, like medicine, we keep reminding you until it’s done.") {
        Rings(AppIcons.BellRinging)
        Bubble("pill", "Medicine · 8:00 AM", Modifier.align(Alignment.TopStart).padding(top = 24.dp))
        Bubble("pill", "Again · 8:10 AM", Modifier.align(Alignment.BottomEnd).padding(bottom = 18.dp))
    },
)

/** Three short pages, shown once when the app is new. */
@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val c = HabitTheme.colors
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == Pages.lastIndex
    BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                val page = Pages[i]
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.widthIn(max = 420.dp).fillMaxWidth().height(290.dp).clearAndSetSemantics { },
                        contentAlignment = Alignment.Center, content = page.picture,
                    )
                    SectionTitle(
                        page.title, Modifier.padding(top = 36.dp),
                        MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                    )
                    Text(
                        page.text, Modifier.widthIn(max = 330.dp).padding(top = 14.dp, bottom = 16.dp),
                        style = MaterialTheme.typography.bodyMedium, color = c.muted, textAlign = TextAlign.Center,
                    )
                }
            }
            Row(
                Modifier.padding(vertical = 14.dp).clearAndSetSemantics { contentDescription = "Page ${pager.currentPage + 1} of ${Pages.size}" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Pages.indices.forEach { i ->
                    val on = i == pager.currentPage
                    val width: Dp by animateDpAsState(if (on) 26.dp else 8.dp, label = "dot")
                    val color by animateColorAsState(if (on) Orange else c.switchOff, label = "dot colour")
                    Box(Modifier.size(width, 8.dp).background(color, CircleShape))
                }
            }
            PillButton(
                if (last) "Get started" else "Next",
                { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
            )
            Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
                if (last) Text("No account. Your habits stay on this phone.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                else TextButton(onDone) { Text("Skip", style = MaterialTheme.typography.labelLarge, color = c.text) }
            }
        }
    }
}

@Composable
private fun Rings(icon: ImageVector) {
    val c = HabitTheme.colors
    Box(Modifier.size(250.dp).background(c.ringOuter, CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(186.dp).background(c.ringInner, CircleShape))
        Box(Modifier.size(118.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(58.dp), tint = Ink)
        }
    }
}

@Composable
private fun Bubble(icon: String, text: String, modifier: Modifier) {
    val c = HabitTheme.colors
    Row(
        modifier.shadow(3.dp, RoundedCornerShape(26.dp)).background(c.card, RoundedCornerShape(26.dp))
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Badge(habitIcon(icon), habitTone(icon), size = 36.dp)
        Text(text, style = MaterialTheme.typography.labelMedium, color = c.text, maxLines = 1)
    }
}

@Composable
private fun Week(modifier: Modifier) {
    val c = HabitTheme.colors
    Row(
        modifier.shadow(3.dp, RoundedCornerShape(26.dp)).background(c.card, RoundedCornerShape(26.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        repeat(5) {
            Box(Modifier.size(28.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
                Icon(AppIcons.Check, null, Modifier.size(15.dp), tint = Ink)
            }
        }
        Text("5 days", Modifier.padding(start = 4.dp, end = 4.dp), style = MaterialTheme.typography.titleSmall, color = c.streak, maxLines = 1)
    }
}
