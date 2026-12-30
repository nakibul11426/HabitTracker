package com.nakibul.hassan.habitbuilder.ui.reminder

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.ui.component.AppSheet
import com.nakibul.hassan.habitbuilder.ui.component.ButtonKind
import com.nakibul.hassan.habitbuilder.ui.component.ChoicePill
import com.nakibul.hassan.habitbuilder.ui.component.PillButton
import com.nakibul.hassan.habitbuilder.ui.component.SectionTitle
import com.nakibul.hassan.habitbuilder.ui.component.glideItem
import com.nakibul.hassan.habitbuilder.ui.component.glideTrack
import com.nakibul.hassan.habitbuilder.ui.component.rememberGlide
import com.nakibul.hassan.habitbuilder.ui.component.timeText
import com.nakibul.hassan.habitbuilder.ui.theme.HabitTheme
import kotlinx.coroutines.launch
import java.time.LocalTime

private val RowHeight = 52.dp
private val Quick = listOf("Morning" to 8 * 60, "Mid-day" to 12 * 60 + 30, "Evening" to 20 * 60 + 30)

fun minutesToTime(minutes: Int): LocalTime = LocalTime.of(minutes / 60, minutes % 60)

/** Time picker. Times are minutes after midnight, in steps of five. */
@Composable
fun TimeSheet(title: String, initial: Int, confirm: (String) -> String, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val context = LocalContext.current
    val c = HabitTheme.colors
    var value by rememberSaveable { mutableIntStateOf(initial / 5 * 5) }
    val day24 = DateFormat.is24HourFormat(context)
    val hour = value / 60
    val minute = value % 60
    AppSheet(onDismiss) {
        SectionTitle(title, Modifier.align(Alignment.CenterHorizontally), MaterialTheme.typography.headlineSmall)
        val glide = rememberGlide(value.takeIf { v -> Quick.any { it.second == v } })
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp).glideTrack(glide, c.selected, c.soft), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Quick.forEach { (name, at) ->
                ChoicePill(name, value == at, { value = at }, Modifier.weight(1f).glideItem(glide, at))
            }
        }
        Box(Modifier.fillMaxWidth().height(RowHeight * 3), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(RowHeight).background(c.soft, RoundedCornerShape(16.dp)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (day24) Wheel("Hour", (0..23).map { "%02d".format(it) }, hour) { value = it * 60 + minute }
                else Wheel("Hour", (1..12).map { "$it" }, (hour + 11) % 12) { value = ((it + 1) % 12 + hour / 12 * 12) * 60 + minute }
                Text(":", style = MaterialTheme.typography.headlineLarge, color = c.text, modifier = Modifier.clearAndSetSemantics { })
                Wheel("Minute", (0..55 step 5).map { "%02d".format(it) }, minute / 5) { value = hour * 60 + it * 5 }
                if (!day24) Wheel("AM or PM", listOf("AM", "PM"), hour / 12) { value = (hour % 12 + it * 12) * 60 + minute }
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Cancel", onDismiss, Modifier.weight(1f), ButtonKind.Soft)
            PillButton(confirm(timeText(context, minutesToTime(value))), { onPick(value); onDismiss() }, Modifier.weight(1.75f))
        }
    }
}

@Composable
private fun Wheel(label: String, items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = HabitTheme.colors
    val list = rememberLazyListState(selected)
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)

    LaunchedEffect(selected) {
        if (!list.isScrollInProgress && list.firstVisibleItemIndex != selected) list.animateScrollToItem(selected)
    }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.collect { moving ->
            if (!moving) {
                val half = (list.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0) / 2
                val at = (list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > half) 1 else 0).coerceIn(items.indices)
                if (at != current) latest(at)
            }
        }
    }
    // Rows have a fixed height, so very large text is limited here. The button repeats the time in full size.
    val density = LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
        LazyColumn(
            Modifier.width(88.dp).height(RowHeight * 3).clearAndSetSemantics {
                contentDescription = label
                stateDescription = items[selected]
                progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..items.lastIndex.toFloat(), items.size - 2)
                setProgress { latest(Math.round(it).coerceIn(items.indices)); true }
            },
            state = list,
            flingBehavior = rememberSnapFlingBehavior(list),
            contentPadding = PaddingValues(vertical = RowHeight),
        ) {
            items(items.size) { i ->
                Box(
                    Modifier.fillMaxWidth().height(RowHeight).clickable(interactionSource = null, indication = null) {
                        scope.launch { list.animateScrollToItem(i) }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        items[i],
                        style = if (i == selected) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
                        color = if (i == selected) c.text else c.muted,
                    )
                }
            }
        }
    }
}
