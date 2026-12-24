package com.nakibul.hassan.habitbuilder.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.domain.HabitHistory
import com.nakibul.hassan.habitbuilder.domain.HabitLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WidgetStateTest {
    private val today = LocalDate.of(2026, 12, 24) // Thursday

    private fun habit(id: Long, vararg done: LocalDate, skipped: Boolean = false, days: Set<DayOfWeek> = DayOfWeek.entries.toSet()) = HabitHistory(
        Habit(id, "Habit $id", days = days, createdOn = today.minusDays(10)),
        done.associateWith { HabitLog(id, it, 1, 1) } + if (skipped) mapOf(today to HabitLog(id, today, 0, 1, true)) else emptyMap(),
    )

    private fun state(vararg all: HabitHistory) = widgetState(all.toList(), today, null, ThemeChoice.SYSTEM, true)

    @Test fun `the next habit is the first one still waiting`() {
        val s = state(habit(1, today), habit(2, skipped = true), habit(3), habit(4))
        assertEquals(3L, s.next?.habit?.id)
        assertEquals(1, s.done)
        assertEquals(.25f, s.part)
    }

    @Test fun `it says why nothing is waiting`() {
        assertEquals("Add your first habit", state().rest)
        assertEquals("Nothing due today", state(habit(1, days = setOf(DayOfWeek.MONDAY))).rest)
        val done = state(habit(1, today))
        assertNull(done.next)
        assertEquals("All done today", done.rest)
        assertEquals("That’s all for today", state(habit(1, today), habit(2, skipped = true)).rest)
    }

    @Test fun `the week runs from Sunday and ticks only full days`() {
        val monday = today.minusDays(3)
        val s = state(habit(1, monday, today), habit(2, monday))
        assertEquals(today.minusDays(4), s.week.first().date)
        assertEquals(7, s.week.size)
        assertEquals(listOf(monday), s.week.filter { it.allDone }.map { it.date })
    }

    @Test fun `every size gets the look that fits it`() {
        fun look(width: Int, height: Int) = WidgetLayout.fitting(DpSize(width.dp, height.dp))
        assertEquals(WidgetLayout.MINI, look(165, 100))
        assertEquals(WidgetLayout.STRIP, look(345, 100))
        assertEquals(WidgetLayout.SQUARE, look(165, 220))
        assertEquals(WidgetLayout.BANNER, look(345, 120))
        assertEquals(WidgetLayout.NARROW, look(165, 340))
        assertEquals(WidgetLayout.LIST, look(345, 220))
        assertEquals(WidgetLayout.FULL, look(345, 340))
        assertEquals(WidgetLayout.WIDE, look(600, 200))
        assertEquals(WidgetLayout.WIDE_FULL, look(600, 340))
        assertEquals(WidgetLayout.MINI, look(50, 20))
        WidgetLayout.entries.forEach { assertEquals(it, WidgetLayout.fitting(it.size)) }
    }
}
