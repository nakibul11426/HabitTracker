package com.nakibul.hassan.habitbuilder.ui.habitform

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.ui.component.AppIcons
import com.nakibul.hassan.habitbuilder.ui.component.Badge
import com.nakibul.hassan.habitbuilder.ui.component.CardRow
import com.nakibul.hassan.habitbuilder.ui.component.CardShape
import com.nakibul.hassan.habitbuilder.ui.component.ScreenBackground
import com.nakibul.hassan.habitbuilder.ui.component.ScreenPadding
import com.nakibul.hassan.habitbuilder.ui.component.SearchBar
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.habitIcon
import com.nakibul.hassan.habitbuilder.ui.component.habitTone
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme

/** Ready-made habits by group. [onPick] gets a name, or "" to start from nothing. */
@Composable
fun HabitLibraryScreen(onClose: () -> Unit, onPick: (String) -> Unit) {
    val c = HabitTheme.colors
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query) { searchPresets(query) }
    BackHandler(searching) { searching = false; query = "" }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            SearchBar(
                "Choose a habit", "Search habits", searching, query, { query = it.take(MAX_NAME) },
                { on -> searching = on; if (!on) query = "" }, onClose,
                Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 10.dp, bottom = 8.dp),
            )
            LazyColumn(
                Modifier.fillMaxSize().navigationBarsPadding().imePadding(),
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (query.isNotBlank()) {
                    presetRows(found, onPick)
                    item(key = "typed") {
                        val name = query.trim()
                        CardRow(AppIcons.Pencil, c.peach, "Create “$name”", if (found.isEmpty()) "Nothing like it here yet" else "Any goal and icon", onClick = { onPick(name) })
                    }
                    return@LazyColumn
                }
                item { CardRow(AppIcons.Pencil, c.peach, "Create your own", "Any name, goal and icon", onClick = { onPick("") }) }
                HabitLibrary.forEach { (group, presets) ->
                    item(key = group) { SectionTitle(group, Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                    presetRows(presets, onPick)
                }
            }
        }
    }
}

private fun LazyListScope.presetRows(presets: List<Preset>, onPick: (String) -> Unit) = items(presets.chunked(2), key = { it.first().name }) { pair ->
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pair.forEach { PresetCard(it, Modifier.weight(1f)) { onPick(it.name) } }
        if (pair.size == 1) Box(Modifier.weight(1f))
    }
}

@Composable
private fun PresetCard(preset: Preset, modifier: Modifier, onClick: () -> Unit) {
    val c = HabitTheme.colors
    Row(
        modifier.fillMaxHeight().heightIn(min = 68.dp).clip(CardShape).background(c.card).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Badge(habitIcon(preset.icon), habitTone(preset.icon), size = 42.dp)
        Column(Modifier.weight(1f)) {
            Text(preset.name, style = MaterialTheme.typography.titleSmall, color = c.text)
            Text(preset.intro, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
    }
}
