package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class StreaksTest {
    private val today = LocalDate.of(2026, 10, 25) // Sunday
    private val habit = Habit(id = 1, name = "Reading", createdOn = LocalDate.of(2026, 10, 1))

    private fun done(vararg days: Int) = days.associate { d ->
        LocalDate.of(2026, 10, d).let { it to HabitLog(1, it, 1, 1) }
    }

    private fun history(logs: Map<LocalDate, HabitLog>, h: Habit = habit, pauses: List<HabitPause> = emptyList()) =
        HabitHistory(h, logs, pauses)

    @Test fun `design example, 13 now and 22 of 25 this month`() {
        val h = history(done(1, 2, 3, 4, 5, 6, 8, 9, 10, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25))
        assertEquals(Streak(13, 13), h.streak(today))
        assertEquals(MonthSummary(22, 25), h.month(YearMonth.of(2026, 10), today))
        assertEquals(88, h.month(YearMonth.of(2026, 10), today).percent)
    }

    @Test fun `new habit has no streak`() {
        assertEquals(Streak(0, 0), history(emptyMap(), habit.copy(createdOn = today)).streak(today))
    }

    @Test fun `today not done yet keeps the streak`() {
        assertEquals(3, history(done(22, 23, 24)).streak(today).current)
    }

    @Test fun `a missed day ends the streak without a new check-in`() {
        assertEquals(Streak(0, 3), history(done(21, 22, 23)).streak(today))
    }

    @Test fun `days off do not break or add`() {
        val weekdays = habit.copy(days = EveryDay - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY)
        // Mon 19 to Fri 23 done. Sat 24 and Sun 25 are off.
        assertEquals(5, history(done(19, 20, 21, 22, 23), weekdays).streak(today).current)
    }

    @Test fun `doing it on a day off still counts`() {
        val weekdays = habit.copy(days = EveryDay - DayOfWeek.SATURDAY - DayOfWeek.SUNDAY)
        assertEquals(3, history(done(22, 23, 24), weekdays).streak(today).current)
    }

    @Test fun `skipped day does not break or add`() {
        val d = LocalDate.of(2026, 10, 24)
        val logs = done(22, 23) + (d to HabitLog(1, d, 0, 1, skipped = true))
        assertEquals(2, history(logs).streak(today).current)
    }

    @Test fun `pause keeps the streak`() {
        val pause = HabitPause(1, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 24))
        assertEquals(3, history(done(17, 18, 19), pauses = listOf(pause)).streak(today).current)
        assertEquals(3, history(done(17, 18, 19), pauses = listOf(pause.copy(end = null))).streak(today).current)
    }

    @Test fun `partial progress is not done`() {
        val d = LocalDate.of(2026, 10, 24)
        assertEquals(DayState.MISSED, history(mapOf(d to HabitLog(1, d, 5, 8))).stateOn(d, today))
    }

    @Test fun `raising the goal does not rewrite old days`() {
        val harder = habit.copy(goalType = GoalType.TIME, goalTarget = 60)
        assertEquals(3, history(done(22, 23, 24), harder).streak(today).current)
    }

    @Test fun `filling in a missed day joins the streaks`() {
        assertEquals(Streak(2, 3), history(done(19, 20, 21, 23, 24)).streak(today))
        assertEquals(Streak(6, 6), history(done(19, 20, 21, 22, 23, 24)).streak(today))
    }

    @Test fun `days before the habit existed are not missed`() {
        val h = history(done(24), habit.copy(createdOn = LocalDate.of(2026, 10, 24)))
        assertEquals(MonthSummary(1, 1), h.month(YearMonth.of(2026, 10), today))
    }

    @Test fun `future month is empty`() {
        assertEquals(0, history(done(24)).month(YearMonth.of(2026, 11), today).percent)
    }
}
