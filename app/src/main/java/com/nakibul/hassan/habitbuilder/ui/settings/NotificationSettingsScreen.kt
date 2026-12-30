package com.nakibul.hassan.habitbuilder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import com.nakibul.hassan.habitbuilder.reminder.REMINDER_CHANNEL
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.AppSheet
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.RadioMark
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.SwitchMark
import com.nakibul.hassan.habitbuilder.ui.component.SwitchRow
import com.nakibul.hassan.habitbuilder.ui.component.daysText
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.minutesText
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.reminder.FixRemindersSheet
import com.nakibul.hassan.habitbuilder.ui.reminder.TimeSheet
import com.nakibul.hassan.habitbuilder.ui.reminder.exactAlarmsAllowed
import com.nakibul.hassan.habitbuilder.ui.reminder.minutesToTime
import com.nakibul.hassan.habitbuilder.ui.reminder.notificationsAllowed
import com.nakibul.hassan.habitbuilder.ui.reminder.openExactAlarmSettings
import com.nakibul.hassan.habitbuilder.ui.reminder.openNotificationSettings
import com.nakibul.hassan.habitbuilder.ui.reminder.rememberNotificationRequest
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import java.time.LocalTime

private val SnoozeChoices = listOf(5, 10, 15, 30, 60)

@Composable
fun NotificationSettingsScreen(onBack: () -> Unit, onAddTime: (Long) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = HabitTheme.colors
    val context = LocalContext.current
    var snooze by rememberSaveable { mutableStateOf(false) }
    var quietSheet by rememberSaveable { mutableStateOf(false) }
    var fixSheet by rememberSaveable { mutableStateOf(false) }
    val exact = exactAlarmsAllowed()
    val allowed = notificationsAllowed()
    val ask = rememberNotificationRequest { }

    ScreenBackground(accentTop = 330.dp) {
        Handoff(state, { ScreenSkeleton(PaddingValues(ScreenPadding, 70.dp), strip = false, rows = 6) }) { all ->
        val s = all.settings
        val habits = all.habits.filter { !it.habit.archived }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = ScreenPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircleButton(AppIcons.ChevronLeft, "Back", onBack)
            ScreenTitle("Settings", "Notifications", Modifier.padding(top = 4.dp, bottom = 8.dp))
            if (!allowed) CardRow(
                AppIcons.Bell, c.red, "Notifications are blocked", "Tap to allow them, or reminders can’t show", onClick = ask,
            ) else if (!exact && s.remindersOn) CardRow(
                AppIcons.Clock, c.red, "Allow on-time reminders", "Without this, they can be up to an hour late",
                onClick = { openExactAlarmSettings(context) },
            )
            SwitchRow(AppIcons.Bell, c.peach, "Allow reminders", "All habits", s.remindersOn, { on -> viewModel.change { copy(remindersOn = on) } })
            CardRow(
                AppIcons.Moon, c.violet, "Quiet hours", "${timeText(context, s.quiet.start)} – ${timeText(context, s.quiet.end)}",
                onClick = { quietSheet = true },
                trailing = { QuietSwitch(s.quiet) { on -> viewModel.change { copy(quiet = quiet.copy(on = on)) } } },
            )
            CardRow(AppIcons.Sound, c.blue, "Sound", "Choose in your phone’s settings", onClick = { openNotificationSettings(context, REMINDER_CHANNEL) })
            CardRow(AppIcons.Clock, c.yellow, "Snooze length", snoozeText(s.snoozeMinutes), onClick = { snooze = true })
            SwitchRow(
                AppIcons.Check, c.mint, "Skip finished habits", "No reminder if already done", s.skipFinished,
                { on -> viewModel.change { copy(skipFinished = on) } },
            )
            CardRow(
                AppIcons.Phone, c.blue, "Reminders not arriving?", "Allow autostart and background use for this app",
                onClick = { fixSheet = true },
            )
            if (habits.isNotEmpty()) {
                SectionTitle("Habit reminders", Modifier.padding(top = 14.dp, bottom = 4.dp))
                habits.forEach { h ->
                    val habit = h.habit
                    SwitchRow(
                        habitIcon(habit.icon), habitTone(habit.icon), habit.name, reminderText(habit, h.paused) { timeText(context, it) },
                        habit.remindersOn,
                        { on -> if (on && habit.reminders.isEmpty()) onAddTime(habit.id) else viewModel.setReminders(habit.id, on) },
                    )
                }
            }
        }
        if (snooze) AppSheet({ snooze = false }) {
            SectionTitle("Snooze length", Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp), MaterialTheme.typography.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SnoozeChoices.forEach { m ->
                    CardRow(
                        AppIcons.Clock, c.yellow, snoozeText(m), null, Modifier.semantics { selected = m == s.snoozeMinutes },
                        container = c.option, onClick = { snooze = false; viewModel.change { copy(snoozeMinutes = m) } },
                        trailing = { RadioMark(m == s.snoozeMinutes) },
                    )
                }
            }
        }
        if (fixSheet) FixRemindersSheet({ fixSheet = false }, { fixSheet = false })
        if (quietSheet) QuietSheet(s.quiet, { quietSheet = false }) { q -> viewModel.change { copy(quiet = q) } }
        }
    }
}

private fun snoozeText(minutes: Int) = if (minutes < 60) "$minutes minutes" else minutesText(minutes)

private fun reminderText(habit: Habit, paused: Boolean, format: (LocalTime) -> String) = when {
    paused -> "Paused"
    !habit.remindersOn -> "Off"
    else -> "${habit.reminders.joinToString(", ") { format(it.time) }}${if (habit.repeatMinutes > 0) " · Important" else ""} · ${daysText(habit.days)}"
}

@Composable
private fun QuietSwitch(quiet: QuietHours, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.toggleable(quiet.on, role = Role.Switch, onValueChange = onChange).padding(vertical = 9.dp)
            .semantics { contentDescription = "Quiet hours" },
    ) { SwitchMark(quiet.on) }
}

@Composable
private fun QuietSheet(quiet: QuietHours, onDismiss: () -> Unit, onChange: (QuietHours) -> Unit) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    AppSheet(onDismiss) {
        SectionTitle("Quiet hours", Modifier.align(Alignment.CenterHorizontally), MaterialTheme.typography.headlineSmall)
        Text(
            "Reminders stay silent and hidden during this time.",
            Modifier.fillMaxWidth().padding(vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = c.muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardRow(AppIcons.Moon, c.violet, "From", timeText(context, quiet.start), container = c.option, onClick = { editing = "from" })
            CardRow(AppIcons.Sun, c.yellow, "To", timeText(context, quiet.end), container = c.option, onClick = { editing = "to" })
        }
    }
    editing?.let { which ->
        val from = which == "from"
        val at = if (from) quiet.start else quiet.end
        TimeSheet(if (from) "Quiet from" else "Quiet until", at.hour * 60 + at.minute, { "Set $it" }, { editing = null }) { t ->
            val picked = minutesToTime(t)
            onChange((if (from) quiet.copy(start = picked) else quiet.copy(end = picked)).copy(on = true))
        }
    }
}
