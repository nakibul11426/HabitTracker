package com.nakibul.hassan.habitbuilder.ui.settings

import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.component.WorkMark
import com.nakibul.hassan.habitbuilder.widget.HabitWidgetReceiver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import android.content.ComponentName
import android.appwidget.AppWidgetManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.AppSheet
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.ConfirmDialog
import com.nakibul.hassan.habitbuilder.ui.component.RadioMark
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.SwitchRow
import com.nakibul.hassan.habitbuilder.ui.component.UndoToast
import com.nakibul.hassan.habitbuilder.ui.component.dateText
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import com.nakibul.hassan.habitbuilder.ui.theme.Orange

private fun ThemeChoice.label() = when (this) {
    ThemeChoice.LIGHT -> "Light"
    ThemeChoice.DARK -> "Dark"
    ThemeChoice.SYSTEM -> "Same as phone"
}

@Composable
fun SettingsScreen(
    padding: PaddingValues, onNotifications: () -> Unit, onManage: () -> Unit, viewModel: SettingsViewModel = hiltViewModel(),
) {
    val c = HabitTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val widgets = remember { AppWidgetManager.getInstance(context) }
    var themeSheet by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.export(uri)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.open(uri)
    }

    ScreenBackground(accentTop = 520.dp) {
        Handoff(state, { ScreenSkeleton(padding, strip = false, rows = 6) }) { s ->
        val archived = s.habits.count { it.habit.archived }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle("Make it yours", "Settings", Modifier.padding(bottom = 8.dp))
            CardRow(AppIcons.Bell, c.peach, "Notifications", "Reminders and quiet hours", onClick = onNotifications)
            CardRow(
                if (s.settings.theme == ThemeChoice.DARK) AppIcons.Moon else AppIcons.Sun, c.yellow, "Theme", s.settings.theme.label(),
                onClick = { themeSheet = true },
            )
            CardRow(
                AppIcons.List, c.blue, "Manage habits",
                "${s.habits.size - archived} active" + if (archived > 0) " · $archived archived" else "", onClick = onManage,
            )
            val canPin = remember { widgets.isRequestPinAppWidgetSupported }
            CardRow(
                AppIcons.Phone, c.violet, "Home screen widget",
                if (canPin) "Mark habits without opening the app" else "Hold your home screen, then choose Widgets",
                onClick = if (canPin) ({ widgets.requestPinAppWidget(ComponentName(context, HabitWidgetReceiver::class.java), null, null) }) else null,
            )
            SwitchRow(
                habitIcon("plant"), c.mint, "Pip, your guide", "Tips, a small party and a face in reminders", s.settings.guide,
                { on -> viewModel.change { copy(guide = on) } },
            )
            SectionTitle("Your data", Modifier.padding(top = 14.dp, bottom = 4.dp))
            CardRow(AppIcons.Upload, c.mint, "Export backup", "Save a copy of your habits", onClick = { runCatching { save.launch(viewModel.backupName()) } }) { WorkMark(exporting) }
            // Some file apps don't know the type of a .json file, so all files are offered and then checked.
            CardRow(AppIcons.Download, c.violet, "Import backup", "Restore from a saved file", onClick = { runCatching { open.launch(arrayOf("*/*")) } }) { WorkMark(importing) }
            CardRow(
                AppIcons.Trash, c.red, "Delete all data", "This can’t be undone", titleColor = c.red.content, onClick = { askDelete = true },
            )
            Text(
                "Your habits stay on this phone.\nNo account and no internet needed.", Modifier.fillMaxWidth().padding(top = 12.dp),
                style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center,
            )
        }
        if (themeSheet) AppSheet({ themeSheet = false }) {
            SectionTitle("Theme", Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp), MaterialTheme.typography.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChoice.entries.forEach { t ->
                    val on = t == s.settings.theme
                    val (icon, tone) = when (t) {
                        ThemeChoice.LIGHT -> AppIcons.Sun to c.yellow
                        ThemeChoice.DARK -> AppIcons.Moon to c.violet
                        ThemeChoice.SYSTEM -> AppIcons.Phone to c.blue
                    }
                    CardRow(
                        icon, tone, t.label(), null,
                        Modifier.border(2.dp, if (on) Orange else Color.Transparent, CardShape).semantics { selected = on },
                        container = c.option, onClick = { viewModel.change { copy(theme = t) } }, trailing = { RadioMark(on) },
                    )
                }
            }
        }
        if (askDelete) ConfirmDialog(
            "Delete all data?", "This removes every habit, its history and your settings. It can’t be undone. Export a backup first if you may want them back.",
            "Delete all", onConfirm = { askDelete = false; viewModel.deleteEverything() }, onDismiss = { askDelete = false },
        )
        pending?.let { b ->
            ConfirmDialog(
                "Restore this backup?",
                "It has ${habitCount(b.habits.size)}, saved ${dateText(b.date)}, ${b.date.year}." +
                    if (s.habits.isEmpty()) "" else " It replaces the ${habitCount(s.habits.size)} in the app now.",
                "Restore", onConfirm = viewModel::confirmImport, onDismiss = viewModel::cancelImport, danger = s.habits.isNotEmpty(),
            )
        }
        }
        UndoToast(notice?.text, notice, null, viewModel::dismissNotice, padding, notice?.error == true)
    }
}
