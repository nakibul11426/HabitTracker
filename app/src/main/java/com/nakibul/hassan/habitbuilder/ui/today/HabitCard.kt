package com.nakibul.hassan.habitbuilder.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.domain.DayState
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.DayName
import com.nakibul.hassan.habitbuilder.ui.component.Tilt
import com.nakibul.hassan.habitbuilder.ui.component.WeekOrder
import com.nakibul.hassan.habitbuilder.ui.component.daysCount
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.liquidFill
import com.nakibul.hassan.habitbuilder.ui.component.liquidSplash
import com.nakibul.hassan.habitbuilder.ui.component.progressText
import com.nakibul.hassan.habitbuilder.ui.component.rememberLiquid
import com.nakibul.hassan.habitbuilder.ui.component.tilted
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import com.nakibul.hassan.habitbuilder.ui.theme.Tone
import java.time.format.TextStyle

private val Shape = RoundedCornerShape(22.dp)

/**
 * What to do, whether it is done, and how the week is going. Tapping the card opens its progress.
 * [onTap] is null for an earlier day, which can be seen but not changed.
 */
@Composable
fun HabitCard(row: HabitRow, onTap: (() -> Unit)?, onOpen: () -> Unit, tilt: Tilt, modifier: Modifier = Modifier) {
    val c = HabitTheme.colors
    val tone = habitTone(row.habit.icon)
    val done = row.log?.done == true
    // A finished habit takes on a little of its own colour.
    val container by animateColorAsState(if (done) tone.background.copy(alpha = .45f).compositeOver(c.card) else c.card, label = "card")
    Column(
        modifier.fillMaxWidth().tilted(tilt).clip(Shape).background(container).clickable(onClickLabel = "See progress", onClick = onOpen).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(50.dp).background(tone.background, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Icon(habitIcon(row.habit.icon), null, Modifier.size(26.dp), tint = tone.content)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    row.habit.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = c.text,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(progressText(row.habit, row.log), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    if (row.reminders.isNotEmpty()) ReminderTime(row)
                }
            }
            if (onTap != null) CheckButton(row, tone, onTap) else PastMark(row)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WeekDots(row.week, tone, Modifier.weight(1f))
            Row(
                Modifier.background(if (row.streak > 0) c.streakBand else c.option, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)
                    .clearAndSetSemantics { contentDescription = if (row.streak > 0) "${daysCount(row.streak)} streak" else "No streak yet" },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val color = if (row.streak > 0) c.streak else c.muted
                Icon(AppIcons.Flame, null, Modifier.size(15.dp), tint = color)
                Text(daysCount(row.streak), style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ReminderTime(row: HabitRow) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    val important = row.habit.repeatMinutes > 0
    val color = if (important) c.red.content else c.muted
    val times = row.reminders.map { timeText(context, it) }
    Row(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = (if (important) "Important, reminder at " else "Reminder at ") + times.joinToString(", ")
        },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(if (important) AppIcons.BellRinging else AppIcons.Bell, null, Modifier.size(14.dp), tint = color)
        Text(
            times.first() + if (times.size > 1) " +${times.size - 1}" else "", Modifier.clearAndSetSemantics { },
            style = MaterialTheme.typography.bodySmall, color = color, maxLines = 1,
        )
    }
}

/** Sunday to Saturday: filled when done, ringed today, plain when nothing was due. */
@Composable
private fun WeekDots(week: List<DayState>, tone: Tone, modifier: Modifier) {
    val c = HabitTheme.colors
    val locale = LocalLocale.current.platformLocale
    val done = week.count { it == DayState.DONE }
    Row(
        modifier.clearAndSetSemantics { contentDescription = "This week: ${daysCount(done)} done" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        week.forEachIndexed { i, day ->
            val letter = WeekOrder[i].getDisplayName(TextStyle.NARROW, locale)
            val look = when (day) {
                DayState.DONE -> Modifier.background(tone.content, CircleShape)
                DayState.PENDING -> Modifier.border(1.5.dp, Orange, CircleShape)
                DayState.MISSED -> Modifier.border(1.dp, c.switchOff, CircleShape)
                DayState.SKIPPED -> Modifier.background(c.soft, CircleShape)
                DayState.OFF, DayState.FUTURE -> Modifier
            }
            Box(Modifier.weight(1f, fill = false).widthIn(max = 24.dp).aspectRatio(1f).then(look), contentAlignment = Alignment.Center) {
                val color = when (day) {
                    DayState.DONE -> c.card
                    DayState.PENDING -> c.text
                    DayState.OFF, DayState.FUTURE -> c.disabled
                    else -> c.muted
                }
                DayName(letter, color, MaterialTheme.typography.labelSmall, Modifier.padding(horizontal = 3.dp))
            }
        }
    }
}

/** How an earlier day went. */
@Composable
private fun PastMark(row: HabitRow) {
    val c = HabitTheme.colors
    val done = row.log?.done == true
    val skipped = row.log?.skipped == true
    Box(
        Modifier.padding(4.dp).size(42.dp).background(if (done) Orange else c.soft, CircleShape)
            .semantics { contentDescription = if (done) "Done" else if (skipped) "Skipped" else "Missed" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (done) AppIcons.Check else if (skipped) AppIcons.Minus else AppIcons.Close, null,
            Modifier.size(20.dp), tint = if (done) Ink else c.muted,
        )
    }
}

@Composable
private fun CheckButton(row: HabitRow, tone: Tone, onTap: () -> Unit) {
    val c = HabitTheme.colors
    val done = row.log?.done == true
    val counting = row.habit.goalType == GoalType.COUNT
    val part = row.log?.let { it.value.toFloat() / it.target }?.coerceIn(0f, 1f) ?: 0f
    val progress by animateFloatAsState(part, label = "progress")
    val liquid = rememberLiquid(part, done)
    Box(
        Modifier.size(50.dp).liquidSplash(liquid, tone.content).clip(CircleShape).clickable { liquid.tapped = true; onTap() }
            .semantics {
                role = Role.Button
                contentDescription = if (counting && !done) "Add one to ${row.habit.name}" else "${row.habit.name} done"
                stateDescription = if (done) "Done" else if (counting) progressText(row.habit, row.log) else "Not done"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(42.dp).liquidFill(liquid, c.card).then(
                when {
                    done -> Modifier
                    counting -> Modifier.drawBehind {
                        val w = 4.dp.toPx()
                        val area = Size(size.width - w, size.height - w)
                        val at = Offset(w / 2, w / 2)
                        drawArc(c.soft, 0f, 360f, false, at, area, style = Stroke(w))
                        if (progress > 0) drawArc(Orange, -90f, 360f * progress, false, at, area, style = Stroke(w, cap = StrokeCap.Round))
                    }
                    else -> Modifier.border(2.dp, c.outline, CircleShape)
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                done -> Icon(AppIcons.Check, null, Modifier.size(22.dp), tint = Ink)
                counting -> Icon(AppIcons.Plus, null, Modifier.size(20.dp), tint = c.text)
                else -> Icon(AppIcons.Check, null, Modifier.size(20.dp), tint = c.disabled)
            }
        }
    }
}
