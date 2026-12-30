package com.nakibul.hassan.habitbuilder.ui.reminder

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nakibul.hassan.habitbuilder.domain.QuietHours
import com.nakibul.hassan.habitbuilder.domain.REPEAT_HOURS
import com.nakibul.hassan.habitbuilder.reminder.defaultMessage
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.Badge
import com.nakibul.hassan.habitbuilder.ui.component.ButtonKind
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.ChoicePill
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.SwitchRow
import com.nakibul.hassan.habitbuilder.ui.component.daysText
import com.nakibul.hassan.habitbuilder.ui.component.glideItem
import com.nakibul.hassan.habitbuilder.ui.component.glideTrack
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.component.rememberGlide
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.habitform.Draft
import com.nakibul.hassan.habitbuilder.ui.habitform.TextSheet
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Orange

@Composable
fun SetReminderScreen(
    draft: Draft, quiet: QuietHours, edit: (Draft.() -> Draft) -> Unit, onCancel: () -> Unit, onSave: () -> Unit,
) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    var adding by rememberSaveable { mutableStateOf(false) }
    var changing by rememberSaveable { mutableStateOf<Int?>(null) }
    var askMessage by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onCancel)
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = ScreenPadding)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 10.dp, bottom = 16.dp)) {
                CircleButton(AppIcons.ChevronLeft, "Back", onCancel)
                ScreenTitle(draft.name.ifBlank { "New habit" }, "Set Reminder", Modifier.padding(top = 12.dp, bottom = 16.dp))
                SwitchRow(
                    AppIcons.Bell, c.peach, "Remind me", "${daysText(draft.days)}, same as your habit", draft.remindersOn,
                    { on -> edit { copy(remindersOn = on) } },
                )
                if (draft.remindersOn) {
                    SectionTitle("Time", Modifier.padding(top = 24.dp, bottom = 12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        draft.times.sorted().forEach { t ->
                            TimeChip(timeText(context, minutesToTime(t)), { changing = t }) { edit { copy(times = times - t) } }
                        }
                        Row(
                            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(c.selected)
                                .clickable(role = Role.Button) { adding = true }.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(AppIcons.Plus, null, Modifier.size(16.dp), tint = c.onSelected)
                            Text("Add time", style = MaterialTheme.typography.titleSmall, color = c.onSelected)
                        }
                    }
                    if (draft.times.any { quiet.contains(minutesToTime(it)) }) Text(
                        "Quiet hours are ${timeText(context, quiet.start)} – ${timeText(context, quiet.end)}. " +
                            "Reminders in that time won’t show.",
                        Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = c.red.content,
                    )
                    SectionTitle("Options", Modifier.padding(top = 24.dp, bottom = 12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardRow(
                            AppIcons.Message, c.blue, "Message", "“${draft.message.ifBlank { defaultMessage(draft.name) }}”",
                            onClick = { askMessage = true },
                            trailing = { Icon(AppIcons.Pencil, null, Modifier.size(20.dp), tint = c.text) },
                        )
                        SwitchRow(
                            AppIcons.BellRinging, c.red, "Important habit", "Keep reminding me until it’s done", draft.repeatMinutes > 0,
                            { on -> edit { copy(repeatMinutes = if (on) 10 else 0) } },
                        )
                        if (draft.repeatMinutes > 0) Column(
                            Modifier.fillMaxWidth().background(c.card, CardShape).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Remind me every", style = MaterialTheme.typography.titleSmall, color = c.text)
                            val glide = rememberGlide(draft.repeatMinutes)
                            FlowRow(
                                Modifier.glideTrack(glide, c.selected, c.soft),
                                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(5, 10, 15, 30).forEach { m ->
                                    ChoicePill("$m min", draft.repeatMinutes == m, { edit { copy(repeatMinutes = m) } }, Modifier.glideItem(glide, m), height = 48.dp)
                                }
                            }
                            Text(
                                "Stops when you tap Done or Skip, or after $REPEAT_HOURS hours.",
                                style = MaterialTheme.typography.bodySmall, color = c.muted,
                            )
                        } else SwitchRow(
                            AppIcons.Repeat, c.violet, "Remind me again", "Once more after 30 min if not done", draft.remindAgain,
                            { on -> edit { copy(remindAgain = on) } },
                        )
                        if (!exactAlarmsAllowed()) CardRow(
                            AppIcons.Clock, c.yellow, "Allow on-time reminders", "Without this, they can be up to an hour late",
                            onClick = { openExactAlarmSettings(context) },
                        )
                    }
                }
            }
            PillButton(
                "Save reminder", onSave, Modifier.fillMaxWidth().padding(vertical = 10.dp),
                enabled = !draft.remindersOn || draft.times.isNotEmpty(),
            )
        }
    }
    if (adding) TimeSheet("Add a time", 20 * 60 + 30, { "Add $it" }, { adding = false }) { t ->
        edit { copy(times = (times + t).distinct()) }
    }
    changing?.let { old ->
        TimeSheet("Change time", old, { "Set $it" }, { changing = null }) { t -> edit { copy(times = (times - old + t).distinct()) } }
    }
    if (askMessage) TextSheet("Message", draft.message, defaultMessage(draft.name), 60, { askMessage = false }) {
        edit { copy(message = it) }
    }
}

@Composable
private fun TimeChip(text: String, onChange: () -> Unit, onRemove: () -> Unit) {
    val c = HabitTheme.colors
    Row(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(c.card), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, Modifier.clickable(role = Role.Button, onClickLabel = "Change", onClick = onChange).padding(start = 18.dp, top = 14.dp, bottom = 14.dp, end = 2.dp),
            style = MaterialTheme.typography.titleSmall, color = c.text,
        )
        CircleButton(AppIcons.Close, "Remove $text", onRemove, size = 48.dp, iconSize = 15.dp, content = c.muted)
    }
}

/** Explains why the app needs notifications, before Android asks. */
@Composable
fun AllowNotificationsScreen(draft: Draft, onFinished: () -> Unit) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    val request = rememberNotificationRequest(onFinished)
    BackHandler(onBack = onFinished)
    ScreenBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(270.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(250.dp).background(c.ringOuter, CircleShape))
                    Box(Modifier.size(186.dp).background(c.ringInner, CircleShape))
                    Box(Modifier.size(118.dp).background(Orange, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Bell, null, Modifier.size(58.dp), tint = Ink)
                    }
                    val times = draft.times.sorted()
                    times.firstOrNull()?.let { Preview(draft, timeText(context, minutesToTime(it)), Modifier.align(Alignment.TopStart).padding(top = 24.dp)) }
                    times.getOrNull(1)?.let { Preview(draft, timeText(context, minutesToTime(it)), Modifier.align(Alignment.BottomEnd).padding(bottom = 10.dp)) }
                }
                SectionTitle("Get reminded\nat the right time", Modifier.padding(top = 32.dp), MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center))
                Text(
                    "Allow notifications so we can nudge you when a habit is due. We’ll only send the reminders you set.",
                    Modifier.widthIn(max = 330.dp).padding(top = 14.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodyMedium, color = c.muted, textAlign = TextAlign.Center,
                )
            }
            PillButton("Allow notifications", request, Modifier.fillMaxWidth())
            PillButton("Not now", onFinished, Modifier.fillMaxWidth().padding(top = 10.dp), ButtonKind.Soft)
            Text(
                "You can change this anytime in Settings", Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall, color = c.muted,
            )
        }
    }
}

@Composable
private fun Preview(draft: Draft, time: String, modifier: Modifier) {
    val c = HabitTheme.colors
    Row(
        modifier.shadow(3.dp, RoundedCornerShape(26.dp)).background(c.card, RoundedCornerShape(26.dp)).padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Badge(habitIcon(draft.icon), habitTone(draft.icon), size = 36.dp)
        Text(
            draft.name.ifBlank { "New habit" }, Modifier.widthIn(max = 120.dp), style = MaterialTheme.typography.labelMedium,
            color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text("· $time", style = MaterialTheme.typography.labelMedium, color = c.text, maxLines = 1)
    }
}

/** Whether Android lets the app show notifications. Checked again each time the app comes back. */
@Composable
fun notificationsAllowed(): Boolean {
    val context = LocalContext.current
    var allowed by rememberSaveable { mutableStateOf(areNotificationsAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = areNotificationsAllowed(context)
        onPauseOrDispose { }
    }
    return allowed
}

/** Whether Android lets alarms go off at the exact minute. Checked again each time the app comes back. */
@Composable
fun exactAlarmsAllowed(): Boolean {
    val alarms = LocalContext.current.getSystemService(AlarmManager::class.java)
    fun check() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
    var allowed by rememberSaveable { mutableStateOf(check()) }
    LifecycleResumeEffect(Unit) {
        allowed = check()
        onPauseOrDispose { }
    }
    return allowed
}

fun areNotificationsAllowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

/** Asks for notification permission, or opens the phone's settings when Android no longer lets the app ask. */
@Composable
fun rememberNotificationRequest(onFinished: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val canAskAgain = (context as? Activity)?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.POST_NOTIFICATIONS)
        } == true
        if (!granted && !canAskAgain) openNotificationSettings(context)
        onFinished()
    }
    return {
        if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else {
            openNotificationSettings(context)
            onFinished()
        }
    }
}

fun openNotificationSettings(context: Context, channel: String? = null) {
    val action = if (channel == null) Settings.ACTION_APP_NOTIFICATION_SETTINGS else Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
    val intent = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    if (channel != null) intent.putExtra(Settings.EXTRA_CHANNEL_ID, channel)
    runCatching { context.startActivity(intent) }
}

/** This app's page in the phone's settings, where brands like vivo keep autostart and battery options. */
fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
    }
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= 31) runCatching {
        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }
}
