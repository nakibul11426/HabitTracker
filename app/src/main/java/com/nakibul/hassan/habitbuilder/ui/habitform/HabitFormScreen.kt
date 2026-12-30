package com.nakibul.hassan.habitbuilder.ui.habitform

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.AppSheet
import com.nakibul.hassan.habitbuilder.ui.component.Badge
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.ConfirmDialog
import com.nakibul.hassan.habitbuilder.ui.component.DONE_MILLIS
import com.nakibul.hassan.habitbuilder.ui.component.DayName
import com.nakibul.hassan.habitbuilder.ui.component.Glide
import com.nakibul.hassan.habitbuilder.ui.component.HabitIcons
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.WeekOrder
import com.nakibul.hassan.habitbuilder.ui.component.Work
import com.nakibul.hassan.habitbuilder.ui.component.daysText
import com.nakibul.hassan.habitbuilder.ui.component.full
import com.nakibul.hassan.habitbuilder.ui.component.glideItem
import com.nakibul.hassan.habitbuilder.ui.component.glideTrack
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.minutesText
import com.nakibul.hassan.habitbuilder.ui.component.motionOn
import com.nakibul.hassan.habitbuilder.ui.component.rememberGlide
import com.nakibul.hassan.habitbuilder.ui.component.short
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.reminder.AllowNotificationsScreen
import com.nakibul.hassan.habitbuilder.ui.reminder.SetReminderScreen
import com.nakibul.hassan.habitbuilder.ui.reminder.areNotificationsAllowed
import com.nakibul.hassan.habitbuilder.ui.reminder.minutesToTime
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.LocalTime

private enum class Step { FORM, REMINDER, ALLOW }

@Composable
fun HabitFormScreen(onClose: () -> Unit, onAdded: () -> Unit, viewModel: HabitFormViewModel = hiltViewModel()) {
    val current by viewModel.draft.collectAsStateWithLifecycle()
    val draft = current ?: return ScreenBackground { }
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val work by viewModel.work.collectAsStateWithLifecycle()
    val close = { if (work == Work.IDLE) { if (viewModel.changed) askDiscard = true else onClose() } }
    LaunchedEffect(work) {
        if (work != Work.DONE) return@LaunchedEffect
        if (motionOn()) delay(DONE_MILLIS)
        if (viewModel.isNew) onAdded() else onClose()
    }

    val context = LocalContext.current
    val quiet by viewModel.quiet.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableStateOf(if (viewModel.startAtReminder) Step.REMINDER else Step.FORM) }
    // The reminder settings to go back to if the user leaves without saving them.
    var more by rememberSaveable { mutableStateOf(!viewModel.isNew) }
    var before by rememberSaveable { mutableStateOf<String?>(null) }

    when (step) {
        Step.FORM -> {
            BackHandler(onBack = close)
            HabitForm(draft, viewModel.isNew, more, { more = it }, viewModel::edit, viewModel::rename, { step = Step.REMINDER }, viewModel::save, close, work)
        }
        Step.REMINDER -> {
            LaunchedEffect(Unit) {
                if (before == null) {
                    before = Json.encodeToString(draft)
                    if (draft.times.isEmpty()) viewModel.edit { copy(remindersOn = true, times = listOf(8 * 60)) }
                }
            }
            SetReminderScreen(
                draft, quiet ?: QuietHours(false, LocalTime.MIN, LocalTime.MIN), viewModel::edit,
                onCancel = {
                    before?.let { Json.decodeFromString<Draft>(it) }?.let { old ->
                        viewModel.edit { copy(remindersOn = old.remindersOn, times = old.times, message = old.message, remindAgain = old.remindAgain, repeatMinutes = old.repeatMinutes) }
                    }
                    before = null
                    step = Step.FORM
                },
                onSave = {
                    before = null
                    step = if (draft.remindersOn && !areNotificationsAllowed(context)) Step.ALLOW else Step.FORM
                },
            )
        }
        Step.ALLOW -> AllowNotificationsScreen(draft) { step = Step.FORM }
    }
    if (askDiscard) ConfirmDialog(
        title = "Discard changes?", message = "What you changed here won’t be saved.", confirm = "Discard",
        onConfirm = { askDiscard = false; onClose() }, onDismiss = { askDiscard = false }, hold = false,
    )
}

@Composable
private fun HabitForm(
    draft: Draft, isNew: Boolean, more: Boolean, onMore: (Boolean) -> Unit, edit: (Draft.() -> Draft) -> Unit, onRename: (String) -> Unit,
    onReminder: () -> Unit, onSave: () -> Unit, onClose: () -> Unit, work: Work,
) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    var allIcons by rememberSaveable { mutableStateOf(false) }
    var askReason by rememberSaveable { mutableStateOf(false) }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = ScreenPadding)) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp)) {
                CircleButton(AppIcons.Close, "Close", onClose, iconSize = 20.dp)
                SectionTitle(
                    if (isNew) "Add Habit" else "Edit Habit", Modifier.align(Alignment.Center),
                    MaterialTheme.typography.headlineSmall,
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 16.dp)) {
                Label("Habit name")
                AppTextField(draft.name, onRename, "What do you want to do?", "Habit name")

                Label("Daily goal", Modifier.padding(top = 24.dp))
                val glide = rememberGlide(draft.goalType)
                Row(Modifier.fillMaxWidth().background(c.card, RoundedCornerShape(28.dp)).padding(4.dp).glideTrack(glide, c.selected)) {
                    GoalTab("Yes / No", draft.goalType == GoalType.CHECK, Modifier.weight(1f).glideItem(glide, GoalType.CHECK)) { edit { copy(goalType = GoalType.CHECK) } }
                    GoalTab("Count", draft.goalType == GoalType.COUNT, Modifier.weight(1f).glideItem(glide, GoalType.COUNT)) { edit { copy(goalType = GoalType.COUNT) } }
                    GoalTab("Time", draft.goalType == GoalType.TIME, Modifier.weight(1f).glideItem(glide, GoalType.TIME)) { edit { copy(goalType = GoalType.TIME) } }
                }
                when (draft.goalType) {
                    GoalType.CHECK -> Unit
                    GoalType.COUNT -> {
                        Stepper(
                            listOf(draft.count.toString(), draft.unit.trim().ifBlank { "times" }).joinToString(" "),
                            draft.count > 1, draft.count < 100,
                        ) { up -> edit { copy(count = (count + if (up) 1 else -1).coerceIn(1, 100)) } }
                        AppTextField(
                            draft.unit, { edit { copy(unit = it.take(20)) } }, "Glasses, pages, times…", "What to count",
                            Modifier.padding(top = 10.dp),
                        )
                    }
                    GoalType.TIME -> Stepper(
                        if (draft.minutes < 60) "${draft.minutes} minutes" else minutesText(draft.minutes),
                        draft.minutes > 1, draft.minutes < 600,
                    ) { up -> edit { copy(minutes = stepMinutes(minutes, up)) } }
                }

                Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label("Repeat on", Modifier.weight(1f))
                    Text(
                        daysText(draft.days), Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.labelMedium,
                        color = if (draft.days.isEmpty()) c.red.content else c.muted,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    WeekOrder.forEach { d ->
                        val on = d in draft.days
                        Box(
                            Modifier.weight(1f).heightIn(min = 58.dp).clip(RoundedCornerShape(23.dp))
                                .background(if (on) Orange else c.card)
                                .toggleable(on, role = Role.Checkbox) { edit { copy(days = if (on) days - d else days + d) } }
                                .semantics { contentDescription = d.full() },
                            contentAlignment = Alignment.Center,
                        ) {
                            DayName(d.short(), if (on) Ink else c.muted, MaterialTheme.typography.labelMedium, Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }

                CardRow(
                    AppIcons.Bell, c.peach, "Reminder",
                    if (draft.remindersOn && draft.times.isNotEmpty()) draft.times.sorted().joinToString(", ") { timeText(context, minutesToTime(it)) } +
                        (if (draft.repeatMinutes > 0) " · Important" else "") else "Off",
                    modifier = Modifier.padding(top = 24.dp), onClick = onReminder,
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(CardShape).background(c.card)
                        .clickable(role = Role.Button, onClickLabel = if (more) "Hide" else "Show") { onMore(!more) }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("More options", style = MaterialTheme.typography.bodyLarge, color = c.text)
                        if (!more) Text("Icon and reason", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    Icon(if (more) AppIcons.ChevronUp else AppIcons.ChevronDown, null, Modifier.size(20.dp), tint = c.text)
                }
                if (more) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardRow(
                            habitIcon(draft.icon), habitTone(draft.icon), "Icon", HabitIcons.get(draft.icon).label, onClick = { allIcons = true },
                        )
                        CardRow(
                            AppIcons.Pencil, c.blue, "Why it matters", draft.reason.ifBlank { "Add a reason to keep going" },
                            onClick = { askReason = true },
                        )
                    }
                }
            }
            PillButton("Save habit", onSave, Modifier.fillMaxWidth().padding(vertical = 10.dp), enabled = draft.valid, work = work)
        }
    }
    if (allIcons) IconSheet(draft.icon, { allIcons = false }) { edit { copy(icon = it, iconChosen = true) } }
    if (askReason) TextSheet("Why it matters", draft.reason, "Read more, scroll less", 80, { askReason = false }) {
        edit { copy(reason = it) }
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = HabitTheme.colors.text)

@Composable
fun AppTextField(
    value: String, onChange: (String) -> Unit, placeholder: String, label: String,
    modifier: Modifier = Modifier, container: Color = HabitTheme.colors.card,
) {
    val c = HabitTheme.colors
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
        singleLine = true,
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { focus.clearFocus() },
        cursorBrush = SolidColor(Orange),
        decorationBox = { field ->
            Box(
                Modifier.heightIn(min = 54.dp).background(container, RoundedCornerShape(14.dp))
                    .border(1.5.dp, if (focused) Orange else Color.Transparent, RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.muted, maxLines = 1)
                field()
            }
        },
    )
}

@Composable
private fun GoalTab(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HabitTheme.colors
    val color by animateColorAsState(if (on) c.onSelected else c.muted, label = "goal")
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
            .selectable(on, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1) }
}

@Composable
private fun Stepper(text: String, canLess: Boolean, canMore: Boolean, onStep: (Boolean) -> Unit) {
    val c = HabitTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).background(c.card, RoundedCornerShape(14.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleButton(AppIcons.Minus, "Less", { onStep(false) }, size = 48.dp, iconSize = 18.dp, container = c.soft, enabled = canLess)
        Text(
            text, Modifier.weight(1f).padding(horizontal = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleLarge, color = c.text, textAlign = TextAlign.Center,
        )
        CircleButton(AppIcons.Plus, "More", { onStep(true) }, size = 48.dp, iconSize = 18.dp, container = c.soft, enabled = canMore)
    }
}

@Composable
private fun IconSheet(selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AppSheet(onDismiss) {
        SectionTitle("Icon", Modifier.align(Alignment.CenterHorizontally), MaterialTheme.typography.headlineSmall)
        HabitIcons.groups.forEach { (group, icons) ->
            Label(group, Modifier.padding(top = 18.dp))
            icons.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    row.forEach { item ->
                        val on = item.key == selected
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(58.dp).clip(CircleShape).border(2.5.dp, if (on) Orange else Color.Transparent, CircleShape)
                                    .selectable(on, role = Role.RadioButton) { onSelect(item.key); onDismiss() }
                                    .semantics { contentDescription = item.label },
                                contentAlignment = Alignment.Center,
                            ) { Badge(item.image, habitTone(item.key), size = 48.dp) }
                        }
                    }
                    repeat(5 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Bottom sheet with one text field. */
@Composable
fun TextSheet(
    title: String, initial: String, placeholder: String, max: Int, onDismiss: () -> Unit, onSave: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AppSheet(onDismiss) {
        SectionTitle(title, Modifier.align(Alignment.CenterHorizontally), MaterialTheme.typography.headlineSmall)
        AppTextField(
            text, { text = it.take(max) }, placeholder, title,
            Modifier.padding(vertical = 16.dp), container = HabitTheme.colors.option,
        )
        PillButton("Save", { onSave(text.trim()); onDismiss() }, Modifier.fillMaxWidth())
    }
}
