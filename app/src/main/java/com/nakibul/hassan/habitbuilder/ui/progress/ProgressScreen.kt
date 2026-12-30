package com.nakibul.hassan.habitbuilder.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.domain.DayState
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.canMark
import com.nakibul.hassan.habitbuilder.domain.month
import com.nakibul.hassan.habitbuilder.domain.stateOn
import com.nakibul.hassan.habitbuilder.domain.streak
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.Badge
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.ChoicePill
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.ConfirmDialog
import com.nakibul.hassan.habitbuilder.ui.component.DayName
import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.OriginMenu
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.UndoToast
import com.nakibul.hassan.habitbuilder.ui.component.WeekOrder
import com.nakibul.hassan.habitbuilder.ui.component.dateText
import com.nakibul.hassan.habitbuilder.ui.component.daysText
import com.nakibul.hassan.habitbuilder.ui.component.glideItem
import com.nakibul.hassan.habitbuilder.ui.component.glideTrack
import com.nakibul.hassan.habitbuilder.ui.component.goalText
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.rememberGlide
import com.nakibul.hassan.habitbuilder.ui.component.short
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val BigCard = RoundedCornerShape(16.dp)

@Composable
fun ProgressScreen(
    padding: PaddingValues, selectedId: Long, onSelect: (Long) -> Unit, onEdit: (Long) -> Unit, onCreate: () -> Unit,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    var menu by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    ScreenBackground {
        Handoff(state, { ScreenSkeleton(padding, strip = false, rowHeight = 120.dp) }) { s ->
            val h = s.habits.firstOrNull { it.habit.id == selectedId } ?: s.habits.firstOrNull()
            Column(
                Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScreenTitle("Streaks and calendar", "Progress", Modifier.weight(1f))
                    if (h != null) Box {
                        CircleButton(AppIcons.More, "Options for ${h.habit.name}", { menu = true })
                        OptionsMenu(
                            menu, h, h.stateOn(s.today, s.today) == DayState.PENDING, onDismiss = { menu = false },
                            onSkip = { menu = false; viewModel.skipToday(h) },
                            onEdit = { menu = false; onEdit(h.habit.id) },
                            onPause = { menu = false; if (h.paused) viewModel.resume(h.habit.id) else viewModel.pause(h.habit.id) },
                            onArchive = { menu = false; viewModel.archive(h) },
                            onDelete = { menu = false; askDelete = true },
                        )
                    }
                }
                if (h == null) NoHabits(onCreate) else {
                    val glide = rememberGlide(h.habit.id)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).glideTrack(glide, HabitTheme.colors.selected, HabitTheme.colors.card),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) { s.habits.forEach { ChoicePill(it.habit.name, it === h, { onSelect(it.habit.id) }, Modifier.glideItem(glide, it.habit.id)) } }
                    HabitProgress(h, s.today, s.open, viewModel::toggle, viewModel::resume)
                }
            }
            if (h != null && askDelete) ConfirmDialog(
                "Delete ${h.habit.name}?", "This removes the habit and its history. It can’t be undone.", "Delete",
                onConfirm = { askDelete = false; viewModel.delete(h.habit.id) }, onDismiss = { askDelete = false },
            )
        }
        UndoToast(undo?.message, undo, viewModel::undo, viewModel::dismissUndo, padding)
    }
}

@Composable
private fun NoHabits(onCreate: () -> Unit) {
    val c = HabitTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionTitle("No progress yet", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Add a habit and your streaks will show here.", style = MaterialTheme.typography.bodyMedium, color = c.muted,
            textAlign = TextAlign.Center,
        )
        PillButton("Add a habit", onCreate, Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

@Composable
private fun HabitProgress(
    h: HabitHistory, today: LocalDate, open: LocalDate?, onToggle: (HabitHistory, LocalDate) -> Unit, onResume: (Long) -> Unit,
) {
    val c = HabitTheme.colors
    val streak = remember(h, today, open) { h.streak(today, open) }
    val thisMonth = YearMonth.from(today)
    var monthText by rememberSaveable(h.habit.id) { mutableStateOf(thisMonth.toString()) }
    val month = minOf(YearMonth.parse(monthText), thisMonth)
    val first = YearMonth.from((h.logs.keys + h.habit.createdOn).min())

    if (h.paused) Row(
        Modifier.fillMaxWidth().clip(CardShape).background(c.yellow.background).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Pause, null, Modifier.size(20.dp), tint = c.yellow.content)
        Text("Paused. Your streak is safe.", Modifier.weight(1f).padding(horizontal = 10.dp), style = MaterialTheme.typography.titleSmall, color = c.text)
        PillButton("Resume", { onResume(h.habit.id) }, Modifier.padding(vertical = 2.dp))
    }

    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StreakCard("Current streak", streak.current, AppIcons.Flame, Orange, Ink, Ink, Ink, Modifier.weight(1f))
        StreakCard("Best streak", streak.best, AppIcons.Chart, c.card, c.text, c.muted, c.violet.content, Modifier.weight(1f))
    }

    Calendar(h, month, today, open, month > first, month < thisMonth, { monthText = month.plusMonths(it).toString() }) { onToggle(h, it) }

    val summary = remember(h, month, today) { h.month(month, today) }
    Column(
        Modifier.fillMaxWidth().background(c.card, BigCard).padding(16.dp).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (month == thisMonth) "This month" else monthName(month, today), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = c.text)
            if (summary.due > 0) Text("${summary.percent}%", style = MaterialTheme.typography.titleLarge, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(c.soft)) {
            if (summary.done > 0) Box(
                Modifier.fillMaxWidth(summary.done.toFloat() / summary.due).fillMaxHeight().background(Orange, RoundedCornerShape(5.dp)),
            )
        }
        Text(
            if (summary.due > 0) "${summary.done} of ${summary.due} ${if (summary.due == 1) "day" else "days"} done" else "Nothing to count yet",
            style = MaterialTheme.typography.bodySmall, color = c.muted,
        )
    }
}

@Composable
private fun StreakCard(
    label: String, days: Int, icon: ImageVector, container: Color, number: Color, text: Color, iconColor: Color, modifier: Modifier,
) {
    Column(
        modifier.fillMaxHeight().background(container, BigCard).padding(horizontal = 14.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, Modifier.size(20.dp), tint = iconColor)
            Text(label, style = MaterialTheme.typography.labelMedium, color = text)
        }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$days", Modifier.alignByBaseline(), style = MaterialTheme.typography.displaySmall, color = number)
            Text(if (days == 1) "day" else "days", Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyLarge, color = text)
        }
    }
}

private fun monthName(month: YearMonth, today: LocalDate): String =
    month.format(DateTimeFormatter.ofPattern(if (month.year == today.year) "LLLL" else "LLLL yyyy"))

@Composable
private fun Calendar(
    h: HabitHistory, month: YearMonth, today: LocalDate, open: LocalDate?, canBack: Boolean, canForward: Boolean,
    onMove: (Long) -> Unit, onMark: (LocalDate) -> Unit,
) {
    val c = HabitTheme.colors
    val lead = WeekOrder.indexOf(month.atDay(1).dayOfWeek)
    val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val weeks = cells.chunked(7).map { w -> w + List(7 - w.size) { null } }
    fun state(d: LocalDate?) = d?.let { h.stateOn(it, today) }

    Column(Modifier.fillMaxWidth().background(c.card, BigCard).padding(horizontal = 6.dp, vertical = 10.dp)) {
        Row(Modifier.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(monthName(month, today), Modifier.weight(1f))
            CircleButton(AppIcons.ChevronLeft, "Previous month", { onMove(-1) }, size = 48.dp, iconSize = 20.dp, enabled = canBack)
            CircleButton(AppIcons.ChevronRight, "Next month", { onMove(1) }, size = 48.dp, iconSize = 20.dp, enabled = canForward)
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            WeekOrder.forEach {
                DayName(it.short(), c.muted, MaterialTheme.typography.labelSmall, Modifier.weight(1f).padding(horizontal = 2.dp))
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEachIndexed { i, day ->
                    val s = state(day)
                    val done = s == DayState.DONE
                    DayCell(
                        day, s, day == today,
                        joinLeft = done && i > 0 && state(week[i - 1]) == DayState.DONE,
                        joinRight = done && i < 6 && state(week[i + 1]) == DayState.DONE,
                        Modifier.weight(1f), if (day != null && h.canMark(day, today, open)) ({ onMark(day) }) else null,
                    )
                }
            }
        }
        Row(
            Modifier.padding(start = 10.dp, top = 8.dp, bottom = 4.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Legend("Done") { drawCircle(Orange) }
            Legend("Missed") { drawCircle(c.outline, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())))) }
            Legend("Today") { drawCircle(c.text, style = Stroke(2.dp.toPx())) }
            if (cells.any { state(it) == DayState.SKIPPED }) Legend("Skipped") { drawCircle(c.soft) }
        }
    }
}

@Composable
private fun Legend(text: String, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).drawBehind(draw))
        Text(text, style = MaterialTheme.typography.bodySmall, color = HabitTheme.colors.muted, maxLines = 1)
    }
}

@Composable
private fun DayCell(
    day: LocalDate?, state: DayState?, isToday: Boolean, joinLeft: Boolean, joinRight: Boolean, modifier: Modifier,
    onMark: (() -> Unit)?,
) {
    if (day == null || state == null) return Box(modifier)
    val c = HabitTheme.colors
    val word = when (state) {
        DayState.DONE -> "done"
        DayState.MISSED -> "missed"
        DayState.SKIPPED -> "skipped"
        DayState.PENDING -> "not done yet"
        DayState.OFF -> "not due"
        DayState.FUTURE -> null
    }
    Box(
        modifier
            .heightIn(min = 46.dp)
            .then(
                if (onMark == null) Modifier
                else Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onMark),
            )
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(dateText(day), if (isToday) "today" else null, word).joinToString(", ")
                if (onMark != null) onClick(if (state == DayState.DONE) "Clear" else "Mark done") { onMark(); true }
            }
            .drawBehind {
                val r = 18.dp.toPx()
                val top = center.y - r
                if (joinLeft) drawRect(c.streakBand, Offset(0f, top), Size(center.x, 2 * r))
                if (joinRight) drawRect(c.streakBand, Offset(center.x, top), Size(size.width - center.x, 2 * r))
                when (state) {
                    DayState.DONE -> drawCircle(Orange, r)
                    DayState.SKIPPED -> drawCircle(c.soft, r)
                    DayState.MISSED -> drawCircle(
                        c.outline, 17.dp.toPx(),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                    )
                    else -> Unit
                }
                if (isToday) drawCircle(c.text, 21.dp.toPx(), style = Stroke(2.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${day.dayOfMonth}", style = MaterialTheme.typography.labelMedium, color = if (state == DayState.DONE) Ink else c.muted,
            maxLines = 1, softWrap = false,
        )
    }
}

@Composable
private fun OptionsMenu(
    open: Boolean, h: HabitHistory, canSkip: Boolean, onDismiss: () -> Unit, onSkip: () -> Unit, onEdit: () -> Unit,
    onPause: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit,
) {
    val c = HabitTheme.colors
    OriginMenu(open, onDismiss) {
        Row(
            Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Badge(habitIcon(h.habit.icon), habitTone(h.habit.icon))
            Column {
                SectionTitle(h.habit.name)
                Text("${goalText(h.habit)} · ${daysText(h.habit.days)}", style = MaterialTheme.typography.bodySmall, color = c.muted)
                if (h.habit.reason.isNotBlank()) Text(h.habit.reason, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardRow(AppIcons.Pencil, c.blue, "Edit habit", "Name, goal, days or reminder", container = c.option, onClick = onEdit) {}
            if (canSkip) CardRow(AppIcons.ChevronRight, c.peach, "Skip today", "A day off that keeps your streak", container = c.option, onClick = onSkip) {}
            if (h.paused) CardRow(AppIcons.Repeat, c.yellow, "Resume", "Start again from today", container = c.option, onClick = onPause) {}
            else CardRow(AppIcons.Pause, c.yellow, "Pause", "Keep your streak while you take a break", container = c.option, onClick = onPause) {}
            CardRow(AppIcons.Archive, c.violet, "Archive", "Hide it and keep the history", container = c.option, onClick = onArchive) {}
            CardRow(AppIcons.Trash, c.red, "Delete", "Removes the habit and its history", container = c.option, titleColor = c.red.content, onClick = onDelete) {}
        }
    }
}
