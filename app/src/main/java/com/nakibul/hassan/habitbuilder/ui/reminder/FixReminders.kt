package com.nakibul.hassan.habitbuilder.ui.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.AppSheet
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme

/** How to stop the phone from closing the app. The names differ per brand, so these are the common ones. */
@Composable
fun FixRemindersSheet(onDismiss: () -> Unit, onFixed: () -> Unit) {
    val c = HabitTheme.colors
    val context = LocalContext.current
    AppSheet(onDismiss) {
        SectionTitle("Help reminders arrive", Modifier.align(Alignment.CenterHorizontally), MaterialTheme.typography.headlineSmall)
        Text(
            "Some phones close apps to save battery, and that cancels reminders. The names can differ on your phone.",
            Modifier.fillMaxWidth().padding(vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardRow(AppIcons.Repeat, c.mint, "Allow autostart", "It may be under Permissions", container = c.option, trailing = {})
            CardRow(AppIcons.Phone, c.blue, "Allow background use", "Look under Battery, and choose no limits", container = c.option, trailing = {})
            CardRow(AppIcons.List, c.violet, "Lock the app in recent apps", "So “clear all” doesn’t close it", container = c.option, trailing = {})
            if (!exactAlarmsAllowed()) CardRow(
                AppIcons.Clock, c.red, "Allow on-time reminders", "Tap to open this setting", container = c.option, onClick = { openExactAlarmSettings(context) },
            )
            PillButton("Open phone settings", { openAppSettings(context) }, Modifier.fillMaxWidth().padding(top = 8.dp))
        }
        TextButton(onFixed, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) {
            Text("I’ve done this", style = MaterialTheme.typography.labelLarge, color = c.text)
        }
    }
}
