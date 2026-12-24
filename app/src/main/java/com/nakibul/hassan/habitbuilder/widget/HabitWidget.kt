package com.nakibul.hassan.habitbuilder.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.GridCells
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.LazyVerticalGrid
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.nakibul.hassan.habitbuilder.MainActivity
import com.nakibul.hassan.habitbuilder.R
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.ui.component.dateText
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import androidx.glance.unit.ColorProvider

/** Widgets are started by Android, so they fetch what they need instead of having it injected. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): HabitRepository
    fun settings(): SettingsRepository
    fun time(): TimeSource
    fun updater(): WidgetUpdater
}

fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

/** One look for each size. The size is the smallest space it needs. */
enum class WidgetLayout(width: Int, height: Int) {
    /** One row high: how the day goes and what comes next. */
    MINI(110, 40), STRIP(250, 40),

    /** The next habit with a button. */
    SQUARE(140, 140), BANNER(250, 110),

    /** All of today's habits. */
    NARROW(155, 250), LIST(250, 165), WIDE(500, 165),

    /** Today's habits and the week. */
    FULL(250, 300), WIDE_FULL(500, 300);

    val size = DpSize(width.dp, height.dp)

    companion object {
        /** The largest look that fits. */
        fun fitting(space: DpSize): WidgetLayout = entries
            .filter { it.size.width <= space.width && it.size.height <= space.height }
            .maxByOrNull { it.size.width.value * it.size.height.value } ?: MINI
    }
}

/** Today's habits on the home screen, each with a button to mark it. */
class HabitWidget : GlanceAppWidget() {
    /**
     * Only the sizes in use are sent. Sending every look at once (SizeMode.Responsive) passes Android's 1 MB limit
     * with about 30 habits, and the widget then silently stops changing.
     */
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = widgetEntryPoint(context)
        app.updater().scheduleNext()
        val states = combine(app.repository().habits, app.settings().settings, app.time().days) { all, settings, day ->
            widgetState(all, day.today, day.open, settings.theme, settings.guide)
        }
        val first = states.first()
        provideContent {
            val state by states.collectAsState(first)
            WidgetContent(state, WidgetLayout.fitting(LocalSize.current))
        }
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = HabitWidget()
}

@Composable
fun WidgetContent(s: WidgetState, layout: WidgetLayout) {
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().shape(R.drawable.widget_background, s.theme.color { background })
            .clickable(actionStartActivity<MainActivity>(), R.drawable.widget_ripple),
    ) {
        when (layout) {
            WidgetLayout.MINI -> Strip(s, button = false)
            WidgetLayout.STRIP -> Strip(s, button = true)
            WidgetLayout.SQUARE -> Square(s)
            WidgetLayout.BANNER -> Banner(s)
            WidgetLayout.NARROW -> Page(s, columns = 1, roomy = false) { ShortHeader(s, wide = false) }
            WidgetLayout.LIST -> Page(s, columns = 1) { ShortHeader(s, wide = true) }
            WidgetLayout.WIDE -> Page(s, columns = 2) { ShortHeader(s, wide = true) }
            WidgetLayout.FULL -> Page(s, columns = 1) { FullHeader(s) }
            WidgetLayout.WIDE_FULL -> Page(s, columns = 2) { FullHeader(s) }
        }
    }
}

@Composable
private fun Strip(s: WidgetState, button: Boolean) {
    val next = s.next
    Row(GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (s.rows.isEmpty()) Face(s, 36.dp) else DayRing(s, 38.dp, 11)
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Label(next?.habit?.name ?: s.rest, s.theme.color { text }, 15, bold = true)
            if (next != null) {
                if (button) Details(next, s) else Label("Up next", s.theme.color { muted }, 12)
            }
        }
        if (button && next != null) MarkButton(next, s)
    }
}

@Composable
private fun Square(s: WidgetState) {
    val next = s.next
    if (next == null) {
        Column(GlanceModifier.fillMaxSize().padding(12.dp), Alignment.CenterVertically, Alignment.CenterHorizontally) {
            Face(s, 72.dp)
            Spacer(GlanceModifier.height(6.dp))
            Label(s.rest, s.theme.color { text }, 14, bold = true)
        }
    } else Column(GlanceModifier.fillMaxSize().padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 14.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DayRing(s, 48.dp, 13)
            Spacer(GlanceModifier.defaultWeight())
            MarkButton(next, s)
        }
        Spacer(GlanceModifier.defaultWeight())
        Label("Up next", s.theme.color { muted }, 12)
        Label(next.habit.name, s.theme.color { text }, 17, bold = true)
        Details(next, s)
    }
}

@Composable
private fun Banner(s: WidgetState) {
    val next = s.next
    if (next == null) Row(GlanceModifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(s, 72.dp)
        Spacer(GlanceModifier.width(14.dp))
        Label(s.rest, s.theme.color { text }, 17, bold = true)
    } else Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp), Alignment.CenterVertically) {
        ShortHeader(s, wide = true)
        HabitLine(next, s)
    }
}

@Composable
private fun Page(s: WidgetState, columns: Int, roomy: Boolean = true, header: @Composable () -> Unit) {
    // The space below keeps the list clear of the round corners.
    Column(GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
        header()
        when {
            s.rows.isEmpty() -> Rest(s)
            columns == 1 -> LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(s.rows, itemId = { it.habit.id }) { row ->
                    // A list row can't have space around it, so the space is part of the row.
                    Box(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) { HabitLine(row, s, roomy) }
                }
            }
            else -> LazyVerticalGrid(GridCells.Fixed(columns), GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(s.rows, itemId = { it.habit.id }) { row ->
                    Box(GlanceModifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, bottom = 6.dp)) { HabitLine(row, s) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Rest(s: WidgetState) {
    Column(GlanceModifier.fillMaxWidth().defaultWeight(), Alignment.CenterVertically, Alignment.CenterHorizontally) {
        Face(s, 64.dp)
        Spacer(GlanceModifier.height(6.dp))
        Label(s.rest, s.theme.color { muted }, 14)
    }
}

@Composable
private fun ShortHeader(s: WidgetState, wide: Boolean) {
    Column(GlanceModifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("Today", s.theme.color { text }, 17, GlanceModifier.defaultWeight(), bold = true)
            if (s.rows.isNotEmpty()) Label(if (wide) "${s.done} of ${s.rows.size} done" else "${s.done}/${s.rows.size}", s.theme.color { muted }, 13)
        }
        if (s.rows.isNotEmpty()) {
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(s.part, GlanceModifier.fillMaxWidth().height(6.dp), ColorProvider(Orange), s.theme.color { streakBand })
        }
    }
}

@Composable
private fun FullHeader(s: WidgetState) {
    Column(GlanceModifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 12.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Label("Today", s.theme.color { text }, 20, bold = true)
                Label(dateText(s.today), s.theme.color { muted }, 13)
            }
            if (s.rows.isNotEmpty()) DayRing(s, 46.dp, 13)
        }
        if (!s.noHabits) {
            Spacer(GlanceModifier.height(10.dp))
            Week(s)
        }
    }
}
