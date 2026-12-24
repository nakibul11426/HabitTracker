package com.nakibul.hassan.habitbuilder.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import com.nakibul.hassan.habitbuilder.MainActivity
import com.nakibul.hassan.habitbuilder.R
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Mood
import com.nakibul.hassan.habitbuilder.ui.component.HabitIcons
import com.nakibul.hassan.habitbuilder.ui.component.WeekOrder
import com.nakibul.hassan.habitbuilder.ui.component.daysCount
import com.nakibul.hassan.habitbuilder.ui.component.letter
import com.nakibul.hassan.habitbuilder.ui.component.pipBitmap
import com.nakibul.hassan.habitbuilder.ui.component.progressText
import com.nakibul.hassan.habitbuilder.ui.component.tone
import com.nakibul.hassan.habitbuilder.ui.theme.Dark
import com.nakibul.hassan.habitbuilder.ui.theme.HabitColors
import com.nakibul.hassan.habitbuilder.ui.theme.Ink
import com.nakibul.hassan.habitbuilder.ui.theme.Light
import com.nakibul.hassan.habitbuilder.ui.theme.Orange
import androidx.glance.color.ColorProvider as DayNightColor

/** The theme chosen in the app, or the phone's own when the user left it to the phone. */
internal fun ThemeChoice.color(pick: HabitColors.() -> Color): ColorProvider = when (this) {
    ThemeChoice.LIGHT -> ColorProvider(Light.pick())
    ThemeChoice.DARK -> ColorProvider(Dark.pick())
    ThemeChoice.SYSTEM -> DayNightColor(day = Light.pick(), night = Dark.pick())
}

internal fun GlanceModifier.shape(drawable: Int, color: ColorProvider) =
    background(ImageProvider(drawable), ContentScale.FillBounds, ColorFilter.tint(color))

@Composable
internal fun Label(
    text: String, color: ColorProvider, size: Int, modifier: GlanceModifier = GlanceModifier, bold: Boolean = false, lines: Int = 1,
) =
    Text(text, modifier, TextStyle(color, size.sp, if (bold) FontWeight.Bold else FontWeight.Medium), maxLines = lines)

/** Today's progress as a ring, with "2/5" inside. */
@Composable
internal fun DayRing(s: WidgetState, size: Dp, text: Int) = Box(
    GlanceModifier.size(size).semantics { contentDescription = "${s.done} of ${s.rows.size} done" }, Alignment.Center,
) {
    Ring(s.part, size, s.theme.color { streakBand })
    if (s.done == s.rows.size) Picture(R.drawable.widget_check, size / 2, ColorProvider(Orange))
    else Label("${s.done}/${s.rows.size}", s.theme.color { this.text }, text, bold = true)
}

@Composable
private fun Ring(part: Float, size: Dp, track: ColorProvider) {
    Image(ImageProvider(ringBitmap(100)), null, GlanceModifier.size(size), colorFilter = ColorFilter.tint(track))
    val percent = (part * 100).toInt().coerceIn(0, 100)
    if (percent > 0) Image(ImageProvider(ringBitmap(percent)), null, GlanceModifier.size(size), colorFilter = ColorFilter.tint(ColorProvider(Orange)))
}

@Composable
private fun Picture(drawable: Int, size: Dp, color: ColorProvider) =
    Image(ImageProvider(drawable), null, GlanceModifier.size(size), colorFilter = ColorFilter.tint(color))

/** Pip when nothing is waiting, or a plain sign for people who hid Pip. */
@Composable
internal fun Face(s: WidgetState, size: Dp) {
    if (s.guide) Image(ImageProvider(pip(s)), null, GlanceModifier.size(size))
    else Box(GlanceModifier.size(size * .8f).shape(R.drawable.widget_circle, ColorProvider(Orange)), Alignment.Center) {
        Picture(if (s.noHabits) R.drawable.widget_plus else R.drawable.widget_check, size * .4f, ColorProvider(Ink))
    }
}

@Composable
internal fun HabitLine(row: WidgetRow, s: WidgetState, roomy: Boolean = true) {
    // A finished habit takes on a little of its own colour, as in the app.
    val card = s.theme.color { if (row.done) tone(row.habit.icon).background.copy(alpha = .45f).compositeOver(card) else card }
    Row(
        GlanceModifier.fillMaxWidth().shape(R.drawable.widget_card, card)
            .clickable(actionStartActivity<MainActivity>(), R.drawable.widget_ripple_card)
            .padding(start = if (roomy) 8.dp else 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (roomy) {
            Box(GlanceModifier.size(38.dp).shape(R.drawable.widget_badge, s.theme.color { tone(row.habit.icon).background }), Alignment.Center) {
                Image(
                    ImageProvider(iconBitmap(HabitIcons.get(row.habit.icon).path)), null, GlanceModifier.size(22.dp),
                    colorFilter = ColorFilter.tint(s.theme.color { tone(row.habit.icon).content }),
                )
            }
            Spacer(GlanceModifier.width(10.dp))
        }
        Column(GlanceModifier.defaultWeight()) {
            Label(row.habit.name, s.theme.color { text }, 15, lines = if (roomy) 1 else 2)
            Details(row, s, streak = roomy)
        }
        MarkButton(row, s)
    }
}

/** The goal, and the streak once there is one. */
@Composable
internal fun Details(row: WidgetRow, s: WidgetState, streak: Boolean = true) = Row(verticalAlignment = Alignment.CenterVertically) {
    Label(progressText(row.habit, row.log), s.theme.color { muted }, 12)
    if (streak && row.streak > 1) {
        Spacer(GlanceModifier.width(8.dp))
        Row(GlanceModifier.semantics { contentDescription = "${daysCount(row.streak)} streak" }, verticalAlignment = Alignment.CenterVertically) {
            Picture(R.drawable.widget_flame, 13.dp, s.theme.color { this.streak })
            Spacer(GlanceModifier.width(2.dp))
            Label("${row.streak}", s.theme.color { this.streak }, 12)
        }
    }
}

@Composable
internal fun MarkButton(row: WidgetRow, s: WidgetState) {
    val counting = row.habit.goalType == GoalType.COUNT
    val label = if (row.done) "${row.habit.name}, done" else if (counting) "Add one to ${row.habit.name}" else "Mark ${row.habit.name} done"
    Box(
        GlanceModifier.size(48.dp)
            .clickable(
                actionRunCallback<MarkAction>(actionParametersOf(MarkAction.HabitId to row.habit.id, MarkAction.Date to s.today.toString())),
                R.drawable.widget_ripple_circle,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val size = 36.dp
        when {
            row.done -> Box(GlanceModifier.size(size).shape(R.drawable.widget_circle, ColorProvider(Orange)), Alignment.Center) {
                Picture(R.drawable.widget_check, 19.dp, ColorProvider(Ink))
            }
            counting -> Box(GlanceModifier.size(size), Alignment.Center) {
                Ring(row.log?.let { it.value.toFloat() / it.target } ?: 0f, size, s.theme.color { streakBand })
                Picture(R.drawable.widget_plus, 17.dp, s.theme.color { text })
            }
            else -> Box(GlanceModifier.size(size), Alignment.Center) {
                Picture(R.drawable.widget_ring, size, s.theme.color { outline })
                Picture(R.drawable.widget_check, 17.dp, s.theme.color { disabled })
            }
        }
    }
}

/** Sunday to Saturday: ticked when everything was done, orange for today. */
@Composable
internal fun Week(s: WidgetState) {
    val full = s.week.count { it.allDone }
    Row(GlanceModifier.fillMaxWidth().semantics { contentDescription = "This week: ${daysCount(full)} fully done" }) {
        s.week.forEachIndexed { i, day ->
            val today = day.date == s.today
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(WeekOrder[i].letter(), s.theme.color { muted }, 11)
                Spacer(GlanceModifier.height(3.dp))
                val circle = GlanceModifier.size(28.dp)
                Box(
                    when {
                        today -> circle.shape(R.drawable.widget_circle, ColorProvider(Orange))
                        day.allDone -> circle.shape(R.drawable.widget_circle, s.theme.color { mint.background })
                        else -> circle
                    },
                    Alignment.Center,
                ) {
                    if (day.allDone) Picture(R.drawable.widget_check, 15.dp, if (today) ColorProvider(Ink) else s.theme.color { mint.content })
                    else Label("${day.date.dayOfMonth}", if (today) ColorProvider(Ink) else s.theme.color { muted }, 12, bold = today)
                }
            }
        }
    }
}

/*
 * Widgets can't draw the app's vector icons or arcs, so these become small pictures that get their colour later.
 * Using the same picture again keeps the message to the home screen small.
 */
private val pictures = LruCache<String, Bitmap>(80)

private fun picture(key: String, side: Int, width: Float, draw: Canvas.(Paint) -> Unit): Bitmap = pictures[key]
    ?: createBitmap(side, side, Bitmap.Config.ALPHA_8).also { bitmap ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        Canvas(bitmap).apply { scale(side / 24f, side / 24f) }.draw(paint)
        pictures.put(key, bitmap)
    }

private fun iconBitmap(path: String) = picture(path, 72, 1.8f) { drawPath(PathParser.createPathFromPathData(path), it) }

private fun ringBitmap(percent: Int) = picture("ring$percent", 144, 2.4f) { drawArc(1.5f, 1.5f, 22.5f, 22.5f, -90f, 3.6f * percent, false, it) }

private fun pip(s: WidgetState): Bitmap {
    val mood = if (s.noHabits) Mood.HELLO else if (s.rows.isEmpty()) Mood.CALM else Mood.HAPPY
    val key = "pip$mood${s.growth}"
    return pictures[key] ?: pipBitmap(mood, s.growth, 192).also { pictures.put(key, it) }
}
