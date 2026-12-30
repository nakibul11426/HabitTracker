package com.nakibul.hassan.habitbuilder.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CircleButton
import com.nakibul.hassan.habitbuilder.ui.component.ConfirmDialog
import com.nakibul.hassan.habitbuilder.ui.component.Handoff
import com.nakibul.hassan.habitbuilder.ui.component.OriginMenu
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.ScreenSkeleton
import com.nakibul.hassan.habitbuilder.ui.component.ScreenTitle
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.daysText
import com.nakibul.hassan.habitbuilder.ui.component.goalText
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme

@Composable
fun ManageHabitsScreen(onBack: () -> Unit, onEdit: (Long) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val c = HabitTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    var chosen by rememberSaveable { mutableLongStateOf(0L) }
    var deleting by rememberSaveable { mutableLongStateOf(0L) }
    ScreenBackground {
        Handoff(state, { ScreenSkeleton(PaddingValues(ScreenPadding, 70.dp), strip = false) }) { s ->
        val (archived, active) = s.habits.partition { it.habit.archived }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = ScreenPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircleButton(AppIcons.ChevronLeft, "Back", onBack)
            ScreenTitle("Settings", "Manage habits", Modifier.padding(top = 4.dp, bottom = 8.dp))
            if (active.isEmpty() && archived.isEmpty()) Text("You have no habits yet.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
            if (active.isNotEmpty()) SectionTitle("Active", Modifier.padding(bottom = 4.dp))
            active.forEach { h ->
                CardRow(
                    habitIcon(h.habit.icon), habitTone(h.habit.icon), h.habit.name,
                    if (h.paused) "Paused" else "${goalText(h.habit)} · ${daysText(h.habit.days)}", onClick = { onEdit(h.habit.id) },
                )
            }
            if (archived.isNotEmpty()) SectionTitle("Archived", Modifier.padding(top = 14.dp, bottom = 4.dp))
            archived.forEach { h ->
                Box {
                    CardRow(
                        habitIcon(h.habit.icon), habitTone(h.habit.icon), h.habit.name, "Hidden, history kept", onClick = { chosen = h.habit.id },
                        trailing = { Icon(AppIcons.More, null, Modifier.size(20.dp), tint = c.text) },
                    )
                    OriginMenu(chosen == h.habit.id, { chosen = 0 }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardRow(AppIcons.Repeat, c.mint, "Restore", "Show it in Today again", container = c.option, onClick = { chosen = 0; viewModel.restore(h.habit.id) }) {}
                            CardRow(
                                AppIcons.Trash, c.red, "Delete", "Removes the habit and its history", container = c.option,
                                titleColor = c.red.content, onClick = { chosen = 0; deleting = h.habit.id },
                            ) {}
                        }
                    }
                }
            }
        }
        archived.firstOrNull { it.habit.id == deleting }?.let { h ->
            ConfirmDialog(
                "Delete ${h.habit.name}?", "This removes the habit and its history. It can’t be undone.", "Delete",
                onConfirm = { deleting = 0; viewModel.delete(h.habit.id) }, onDismiss = { deleting = 0 },
            )
        }
        }
    }
}
