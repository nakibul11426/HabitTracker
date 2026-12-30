package com.nakibul.hassan.habitbuilder.ui.today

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.domain.GRACE_HOUR
import com.nakibul.hassan.habitbuilder.domain.Growth
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.domain.Say
import com.nakibul.hassan.habitbuilder.domain.missedText
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.CelebrationDialog
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.DayName
import com.nakibul.hassan.habitbuilder.ui.component.GuideRow
import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.Pip
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.UndoToast
import com.nakibul.hassan.habitbuilder.ui.component.dateText
import com.nakibul.hassan.habitbuilder.ui.component.glideItem
import com.nakibul.hassan.habitbuilder.ui.component.glideTrack
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.rememberGlide
import com.nakibul.hassan.habitbuilder.ui.component.rememberTilt
import com.nakibul.hassan.habitbuilder.ui.component.short
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.habitform.FirstHabits
import com.nakibul.hassan.habitbuilder.ui.habitform.Preset
import com.nakibul.hassan.habitbuilder.ui.reminder.FixRemindersSheet
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TodayScreen(
    padding: PaddingValues,
    onCreate: () -> Unit,
    onOpenHabit: (Long) -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    val party by viewModel.party.collectAsStateWithLifecycle()
    var fixing by rememberSaveable { mutableStateOf(false) }
    ScreenBackground(accentTop = if (state?.noHabits == false) 470.dp else null) {
        Handoff(state, { ScreenSkeleton(padding, strip = true, rowHeight = 118.dp) }) { TodayContent(it, padding, viewModel::select, viewModel::tap, viewModel::add, viewModel::hideGuide, { fixing = true }, viewModel::closeMissed, onCreate, onOpenHabit) }
        // Undo waits until the party is closed.
        if (party == null) UndoToast(undo?.message, undo, viewModel::undo, viewModel::dismissUndo, padding)
        if (fixing) FixRemindersSheet({ fixing = false }, { fixing = false; viewModel.closeMissed() })
        party?.let { CelebrationDialog(it, viewModel::closeParty) }
    }
}

@Composable
private fun TodayContent(
    state: TodayState,
    padding: PaddingValues,
    onSelect: (LocalDate) -> Unit,
    onTap: (HabitRow, LocalDate) -> Unit,
    onAdd: (Preset) -> Unit,
    onHideGuide: () -> Unit,
    onFix: () -> Unit,
    onCloseMissed: () -> Unit,
    onCreate: () -> Unit,
    onOpenHabit: (Long) -> Unit,
) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    val missed = state.missed?.let { missedText(it, state.today, timeText(context, it.toLocalTime())) }
    val noon = timeText(LocalContext.current, LocalTime.of(GRACE_HOUR, 0))
    val tilt = rememberTilt()
    LazyColumn(Modifier.fillMaxSize().nestedScroll(tilt.connection).statusBarsPadding(), contentPadding = padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item("title") {
            val title = when (state.selected) {
                state.today -> "Today"
                state.today.minusDays(1) -> "Yesterday"
                else -> "Earlier"
            }
            ScreenTitle(dateText(state.selected), title)
        }
        item("week") { WeekStrip(state, onSelect) }
        if (state.noHabits) {
            item("first") { FirstHabitIntro(state.guide, onCreate) }
            items(FirstHabits, key = { it.name }) { p ->
                CardRow(
                    habitIcon(p.icon), habitTone(p.icon), p.name, p.intro, onClick = { onAdd(p) },
                    trailing = { Icon(AppIcons.Plus, "Add", Modifier.size(20.dp), tint = c.text) },
                )
            }
            item("own") { PillButton("See all habits", onCreate, Modifier.fillMaxWidth().padding(top = 4.dp)) }
        } else {
            if (missed != null) item("missed") {
                if (state.guide) GuideRow(
                    Say(Mood.AGAIN, missed), state.growth, null, onCloseMissed, Modifier.padding(top = 8.dp),
                    hideLabel = "Close", action = "Help me fix it", onAction = onFix,
                ) else CardRow(AppIcons.BellRinging, c.red, "A reminder didn’t arrive", "Tap to see how to fix it", Modifier.padding(top = 8.dp), onClick = onFix)
            } else state.say?.let { say ->
                item("guide") {
                    GuideRow(say, state.growth, state.rows.count { it.log?.done == true }, onHideGuide, Modifier.padding(top = 8.dp))
                }
            }
            if (state.selected == state.today && state.open != null && state.forgotten > 0) item("forgotten") {
                CardRow(
                    AppIcons.Clock, c.yellow, "Forgot yesterday?",
                    "${if (state.forgotten == 1) "1 habit" else "${state.forgotten} habits"} can still be marked until $noon",
                    Modifier.padding(top = 8.dp), onClick = { onSelect(state.open) },
                )
            }
            item("heading") {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("My habits", Modifier.weight(1f))
                    if (state.rows.isNotEmpty()) Text(
                        "${state.rows.count { it.log?.done == true }} of ${state.rows.size} done",
                        style = MaterialTheme.typography.labelMedium, color = c.muted,
                    )
                }
            }
            if (state.selected != state.today && state.rows.isNotEmpty()) item("history") {
                Text(
                    if (state.canMark) "You can still mark yesterday until $noon." else "This day can’t be changed any more.", Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.bodySmall, color = c.muted,
                )
            }
            if (state.rows.isEmpty()) item("empty") {
                Column(
                    Modifier.fillMaxWidth().background(c.card, CardShape).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Nothing due", style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        when {
                            state.beforeHabits -> "You hadn’t added any habits yet."
                            state.pausedCount > 0 -> "Paused habits are in Progress."
                            else -> "Enjoy your day off."
                        },
                        style = MaterialTheme.typography.bodySmall, color = c.muted,
                    )
                }
            }
            items(state.rows, key = { it.habit.id }) { row ->
                HabitCard(row, if (state.canMark) ({ onTap(row, state.selected) }) else null, { onOpenHabit(row.habit.id) }, tilt)
            }
        }
    }
}

@Composable
private fun WeekStrip(state: TodayState, onSelect: (LocalDate) -> Unit) {
    val c = HabitTheme.colors
    val glide = rememberGlide(state.selected)
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).glideTrack(glide, Orange, c.card, 23.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.week.forEach { day ->
            val on = day.date == state.selected
            val enabled = day.date <= state.today
            Column(
                Modifier
                    .weight(1f)
                    .glideItem(glide, day.date)
                    .heightIn(min = if (on) 86.dp else 74.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .selectable(on, enabled = enabled, role = Role.Tab) { onSelect(day.date) }
                    .clearAndSetSemantics {
                        contentDescription = dateText(day.date) + if (day.allDone) ", all done" else ""
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (on) 12.dp else 5.dp, Alignment.CenterVertically),
            ) {
                DayName(day.date.dayOfWeek.short(), if (on) Ink else c.muted, MaterialTheme.typography.labelSmall, Modifier.padding(horizontal = 4.dp))
                val dot = when {
                    on -> Color.White
                    day.allDone -> c.mint.background
                    else -> c.background
                }
                Box(Modifier.size(32.dp).background(dot, CircleShape), contentAlignment = Alignment.Center) {
                    if (day.allDone && !on) Icon(AppIcons.Check, null, Modifier.size(15.dp), tint = c.mint.content)
                    else DayName("${day.date.dayOfMonth}", if (on) Ink else c.muted, MaterialTheme.typography.labelMedium, Modifier.padding(horizontal = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun FirstHabitIntro(guide: Boolean, onCreate: () -> Unit) {
    val c = HabitTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (guide) Pip(Mood.HELLO, Growth.SEED, 140.dp)
        else Box(Modifier.size(112.dp).background(c.ringOuter, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(84.dp).background(c.ringInner, CircleShape))
            CircleButton(AppIcons.Plus, "Create a habit", onCreate, size = 56.dp, iconSize = 28.dp, container = Orange, content = Ink)
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle("Add your first habit", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Start small. One habit is enough.", style = MaterialTheme.typography.bodyMedium,
            color = c.muted, textAlign = TextAlign.Center,
        )
    }
}
