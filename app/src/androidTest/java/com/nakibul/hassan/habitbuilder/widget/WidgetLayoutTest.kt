package com.nakibul.hassan.habitbuilder.widget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.view.View
import android.view.View.MeasureSpec.EXACTLY
import android.view.View.MeasureSpec.makeMeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.createBitmap
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Draws every look of the widget at real sizes. The pictures are kept in files/widget to look at. */
@RunWith(AndroidJUnit4::class)
class WidgetLayoutTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val today = LocalDate.of(2026, 12, 24)

    /** About what a phone gives each size. */
    private val real = mapOf(
        WidgetLayout.MINI to DpSize(165.dp, 70.dp), WidgetLayout.STRIP to DpSize(345.dp, 80.dp),
        WidgetLayout.SQUARE to DpSize(165.dp, 180.dp), WidgetLayout.BANNER to DpSize(345.dp, 120.dp),
        WidgetLayout.NARROW to DpSize(165.dp, 300.dp), WidgetLayout.LIST to DpSize(345.dp, 220.dp),
        WidgetLayout.WIDE to DpSize(560.dp, 200.dp), WidgetLayout.FULL to DpSize(345.dp, 345.dp),
        WidgetLayout.WIDE_FULL to DpSize(560.dp, 345.dp),
    )

    private fun habit(id: Long, name: String, icon: String, streak: Int, log: HabitLog? = null, type: GoalType = GoalType.CHECK, target: Int = 1, unit: String = "") =
        HabitHistory(
            Habit(id, name, icon, type, target, unit, createdOn = today.minusDays(30)),
            (1L..streak).map { today.minusDays(it) }.associateWith { HabitLog(id, it, target, target) } + listOfNotNull(log).associateBy { it.date },
        )

    private val some = listOf(
        habit(1, "Prayer", "pray", 20, HabitLog(1, today, 1, 1)),
        habit(2, "Drink water", "drop", 3, HabitLog(2, today, 4, 8), GoalType.COUNT, 8, "glasses"),
        habit(3, "Take medicine", "pill", 5),
        habit(4, "Spend quality time with my children", "child", 2, type = GoalType.TIME, target = 30),
        habit(5, "Walk", "walk", 0, type = GoalType.TIME, target = 15),
    )
    private val finished = listOf(habit(1, "Prayer", "pray", 20, HabitLog(1, today, 1, 1)))

    private fun draw(all: List<HabitHistory>, layout: WidgetLayout, size: DpSize, theme: ThemeChoice, name: String): ViewGroup {
        val state = widgetState(all, today, null, theme, true)
        val widget = object : GlanceAppWidget() {
            override val sizeMode = SizeMode.Exact
            override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { WidgetContent(state, layout) }
        }
        val views = runBlocking { widget.compose(context, size = size) }
        lateinit var root: FrameLayout
        instrumentation.runOnMainSync {
            val px = context.resources.displayMetrics.density
            val w = (size.width.value * px).toInt()
            val h = (size.height.value * px).toInt()
            // Android fills a widget's list only inside its own host view.
            root = AppWidgetHostView(context).apply { setPadding(0, 0, 0, 0) }
            root.addView(views.apply(context, root), FrameLayout.LayoutParams(w, h))
            repeat(2) {
                root.measure(makeMeasureSpec(w, EXACTLY), makeMeasureSpec(h, EXACTLY))
                root.layout(0, 0, w, h)
            }
            val picture = createBitmap(w, h)
            root.draw(Canvas(picture))
            val folder = File(context.filesDir, "widget").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return root
    }

    private fun View.all(): List<View> = listOf(this) + if (this is ViewGroup) (0 until childCount).flatMap { getChildAt(it).all() } else emptyList()
    private fun View.words() = all().filterIsInstance<TextView>().map { it.text.toString() }
    private fun View.buttons() = all().mapNotNull { it.contentDescription?.toString() }

    @Test fun everyLookDrawsAtRealSizes() {
        assertEquals(WidgetLayout.entries.toSet(), real.keys)
        for ((layout, size) in real) for (theme in listOf(ThemeChoice.LIGHT, ThemeChoice.DARK)) {
            val view = draw(some, layout, size, theme, "$layout-$theme")
            assertTrue("$layout shows the next habit", "Drink water" in view.words())
            if (layout != WidgetLayout.MINI) assertTrue("$layout has a button", "Add one to Drink water" in view.buttons())
        }
    }

    @Test fun nothingIsCutOffAtTheSmallestSize() {
        for (layout in WidgetLayout.entries) {
            val view = draw(some, layout, layout.size, ThemeChoice.LIGHT, "$layout-smallest")
            val name = view.all().first { it is TextView && it.text.toString() in setOf("Prayer", "Drink water") }
            val at = Rect(0, 0, name.width, name.height)
            instrumentation.runOnMainSync { view.offsetDescendantRectToMyCoords(name, at) }
            assertTrue("$layout: $at in ${view.height}", !at.isEmpty && at.top >= 0 && at.bottom <= view.height)
        }
    }

    @Test fun aFinishedOrEmptyDaySaysSo() {
        for ((layout, size) in real) {
            assertTrue("$layout empty", "Add your first habit" in draw(emptyList(), layout, size, ThemeChoice.LIGHT, "$layout-empty").words())
            val done = draw(finished, layout, size, ThemeChoice.LIGHT, "$layout-done")
            assertTrue("$layout done", "All done today" in done.words() || "Prayer" in done.words())
        }
    }
}
