package com.nakibul.hassan.habitbuilder.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.nakibul.hassan.habitbuilder.MainActivity
import com.nakibul.hassan.habitbuilder.R
import com.nakibul.hassan.habitbuilder.data.HabitRepository
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import com.nakibul.hassan.habitbuilder.domain.TimeSource
import com.nakibul.hassan.habitbuilder.domain.streak
import com.nakibul.hassan.habitbuilder.ui.component.HabitIcons
import com.nakibul.hassan.habitbuilder.ui.component.progressText
import com.nakibul.hassan.habitbuilder.ui.component.tone
import com.nakibul.hassan.habitbuilder.ui.theme.Dark
import com.nakibul.hassan.habitbuilder.ui.theme.HabitColors
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Light
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import androidx.glance.color.ColorProvider as DayNightColor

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

private data class WidgetRow(val habit: Habit, val log: HabitLog?, val streak: Int)

private data class WidgetState(val date: LocalDate, val rows: List<WidgetRow>, val noHabits: Boolean, val theme: ThemeChoice)

/** Today's habits on the home screen, each with a button to mark it. */
class HabitWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = widgetEntryPoint(context)
        app.updater().scheduleNext()
        val states = combine(app.repository().habits, app.settings().settings, app.time().days) { all, settings, day ->
            WidgetState(
                day.today,
                all.filter { !it.habit.archived && (it.dueOn(day.today) || it.logs[day.today]?.done == true) }
                    .map { WidgetRow(it.habit, it.logs[day.today], it.streak(day.today, day.open).current) },
                all.none { !it.habit.archived }, settings.theme,
            )
        }
        val first = states.first()
        provideContent {
            val state by states.collectAsState(first)
            Content(state)
        }
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = HabitWidget()
}

/** The theme chosen in the app, or the phone's own when the user left it to the phone. */
private fun ThemeChoice.color(pick: HabitColors.() -> Color): ColorProvider = when (this) {
    ThemeChoice.LIGHT -> ColorProvider(Light.pick())
    ThemeChoice.DARK -> ColorProvider(Dark.pick())
    ThemeChoice.SYSTEM -> DayNightColor(day = Light.pick(), night = Dark.pick())
}

private fun GlanceModifier.shape(drawable: Int, color: ColorProvider) =
    background(ImageProvider(drawable), ContentScale.FillBounds, ColorFilter.tint(color))

@Composable
private fun Content(s: WidgetState) {
    val text = s.theme.color { text }
    val muted = s.theme.color { muted }
    val done = s.rows.count { it.log?.done == true }
    Column(
        GlanceModifier.fillMaxSize().shape(R.drawable.widget_background, s.theme.color { background })
            .clickable(actionStartActivity<MainActivity>()).padding(start = 12.dp, end = 12.dp, top = 14.dp),
    ) {
        Row(GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Today", GlanceModifier.defaultWeight(), style = TextStyle(text, 18.sp, FontWeight.Bold), maxLines = 1)
            if (s.rows.isNotEmpty()) Text(
                if (done == s.rows.size) "All done" else "$done of ${s.rows.size} done",
                style = TextStyle(muted, 13.sp, FontWeight.Medium), maxLines = 1,
            )
        }
        if (s.rows.isEmpty()) Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
            Text(if (s.noHabits) "Tap to add your first habit" else "Nothing due today", style = TextStyle(muted, 14.sp))
        } else {
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                done.toFloat() / s.rows.size, GlanceModifier.fillMaxWidth().height(6.dp).padding(horizontal = 4.dp),
                ColorProvider(Orange), s.theme.color { soft },
            )
            Spacer(GlanceModifier.height(10.dp))
            LazyColumn(GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(s.rows, itemId = { it.habit.id }) { row ->
                    // A list row can't have space around it, so the space is part of the row.
                    Box(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) { HabitLine(row, s) }
                }
            }
        }
    }
}

@Composable
private fun HabitLine(row: WidgetRow, s: WidgetState) {
    val tone = row.habit.icon
    Row(
        GlanceModifier.fillMaxWidth().shape(R.drawable.widget_card, s.theme.color { card })
            .clickable(actionStartActivity<MainActivity>()).padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            GlanceModifier.size(38.dp).shape(R.drawable.widget_badge, s.theme.color { tone(tone).background }),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                ImageProvider(iconBitmap(row.habit.icon)), null, GlanceModifier.size(22.dp),
                colorFilter = ColorFilter.tint(s.theme.color { tone(tone).content }),
            )
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(row.habit.name, style = TextStyle(s.theme.color { text }, 15.sp, FontWeight.Medium), maxLines = 1)
            Text(
                progressText(row.habit, row.log) + if (row.streak > 1) " · ${row.streak}-day streak" else "",
                style = TextStyle(s.theme.color { muted }, 12.sp), maxLines = 1,
            )
        }
        MarkButton(row, s)
    }
}

@Composable
private fun MarkButton(row: WidgetRow, s: WidgetState) {
    val done = row.log?.done == true
    val counting = row.habit.goalType == GoalType.COUNT
    val label = if (done) "${row.habit.name}, done" else if (counting) "Add one to ${row.habit.name}" else "Mark ${row.habit.name} done"
    Box(
        GlanceModifier.size(48.dp)
            .clickable(actionRunCallback<MarkAction>(actionParametersOf(MarkAction.HabitId to row.habit.id, MarkAction.Date to s.date.toString())))
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val size: Dp = 34.dp
        when {
            done -> Box(GlanceModifier.size(size).shape(R.drawable.widget_circle, ColorProvider(Orange)), Alignment.Center) {
                Image(ImageProvider(R.drawable.widget_check), null, GlanceModifier.size(18.dp), colorFilter = ColorFilter.tint(ColorProvider(Ink)))
            }
            counting -> Box(GlanceModifier.size(size).shape(R.drawable.widget_circle, s.theme.color { soft }), Alignment.Center) {
                Image(ImageProvider(R.drawable.widget_plus), null, GlanceModifier.size(18.dp), colorFilter = ColorFilter.tint(s.theme.color { text }))
            }
            else -> Image(ImageProvider(R.drawable.widget_ring), null, GlanceModifier.size(size), colorFilter = ColorFilter.tint(s.theme.color { outline }))
        }
    }
}

private const val ICON_PIXELS = 72

/** Widgets can't draw the app's vector icons, so the outline is drawn into a small picture. */
private fun iconBitmap(key: String): Bitmap = createBitmap(ICON_PIXELS, ICON_PIXELS).also { bitmap ->
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    Canvas(bitmap).apply { scale(ICON_PIXELS / 24f, ICON_PIXELS / 24f) }
        .drawPath(PathParser.createPathFromPathData(HabitIcons.get(key).path), paint)
}
