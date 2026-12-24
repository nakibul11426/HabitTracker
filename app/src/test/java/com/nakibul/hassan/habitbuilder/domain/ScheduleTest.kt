package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ScheduleTest {
    private val sunday = LocalDate.of(2026, 10, 25)
    private val half8 = LocalTime.of(20, 30)
    private val habit = Habit(id = 1, name = "Reading", remindersOn = true, createdOn = sunday)
    private fun next(h: Habit, at: LocalDateTime, pauses: List<HabitPause> = emptyList()) =
        HabitHistory(h, pauses = pauses).nextReminder(half8, at)

    @Test fun `later today, then tomorrow`() {
        assertEquals(sunday.atTime(half8), next(habit, sunday.atTime(9, 0)))
        assertEquals(sunday.plusDays(1).atTime(half8), next(habit, sunday.atTime(half8)))
    }

    @Test fun `only on habit days`() {
        val wednesdays = habit.copy(days = setOf(DayOfWeek.WEDNESDAY))
        assertEquals(LocalDate.of(2026, 10, 28).atTime(half8), next(wednesdays, sunday.atTime(9, 0)))
    }

    @Test fun `one day a week, already passed today, comes back next week`() {
        val sundays = habit.copy(days = setOf(DayOfWeek.SUNDAY))
        assertEquals(sunday.plusDays(7).atTime(half8), next(sundays, sunday.atTime(21, 0)))
    }

    @Test fun `none when off, archived or paused`() {
        val at = sunday.atTime(9, 0)
        assertNull(next(habit.copy(remindersOn = false), at))
        assertNull(next(habit.copy(archived = true), at))
        assertNull(next(habit, at, listOf(HabitPause(1, sunday, null))))
    }

    @Test fun `quiet hours past midnight`() {
        val q = QuietHours(true, LocalTime.of(22, 0), LocalTime.of(7, 0))
        assertTrue(q.contains(LocalTime.of(22, 0)))
        assertTrue(q.contains(LocalTime.of(3, 0)))
        assertFalse(q.contains(LocalTime.of(7, 0)))
        assertFalse(q.contains(half8))
        assertFalse(q.copy(on = false).contains(LocalTime.of(3, 0)))
        assertTrue(QuietHours(true, LocalTime.of(13, 0), LocalTime.of(14, 0)).contains(LocalTime.of(13, 30)))
    }

    @Test fun `no reminder when done or skipped`() {
        fun h(log: HabitLog?) = HabitHistory(habit, listOfNotNull(log).associateBy { it.date })
        assertTrue(h(null).shouldRemind(sunday, true))
        assertFalse(h(habit.finished(sunday)).shouldRemind(sunday, true))
        assertTrue(h(habit.finished(sunday)).shouldRemind(sunday, false))
        assertFalse(h(habit.skipped(sunday)).shouldRemind(sunday, false))
    }

    @Test fun `check-in taps`() {
        val yes = habit.tapped(null, sunday)!!
        assertTrue(yes.done)
        assertNull(habit.tapped(yes, sunday))
        val water = habit.copy(goalType = GoalType.COUNT, goalTarget = 2)
        val one = water.tapped(null, sunday)!!
        assertFalse(one.done)
        val two = water.tapped(one, sunday)!!
        assertTrue(two.done)
        assertEquals(1, water.tapped(two, sunday)!!.value)
        assertTrue(habit.tapped(habit.skipped(sunday), sunday)!!.done)
        val reading = habit.copy(goalType = GoalType.TIME, goalTarget = 20)
        assertEquals(20, reading.tapped(null, sunday)!!.value)
    }

    @Test fun `finds the next reminder of all habits, and the ones just due`() {
        fun h(id: Long, vararg times: LocalTime) =
            HabitHistory(habit.copy(id = id, reminders = times.map { Reminder(time = it) }))
        val a = h(1, LocalTime.of(8, 0), half8)
        val b = h(2, LocalTime.of(14, 0))
        assertEquals(sunday.atTime(14, 0), listOf(a, b).mapNotNull { it.nextAlarm(sunday.atTime(8, 0)) }.min())
        // The alarm for 14:00 arrives a few minutes late.
        assertTrue(b.hadReminder(sunday.atTime(14, 0), sunday.atTime(14, 6)))
        assertFalse(a.hadReminder(sunday.atTime(14, 0), sunday.atTime(14, 6)))
    }

    private val medicine = habit.copy(
        repeatMinutes = 10, reminders = listOf(Reminder(time = LocalTime.of(8, 0)), Reminder(time = half8)),
    )
    private fun medicine(log: HabitLog? = null) = HabitHistory(medicine, listOfNotNull(log).associateBy { it.date })

    @Test fun `important habit repeats until done, for two hours`() {
        val h = medicine()
        assertEquals(sunday.atTime(8, 0), h.nextAlarm(sunday.atTime(7, 0)))
        assertEquals(sunday.atTime(8, 10), h.nextAlarm(sunday.atTime(8, 0)))
        assertEquals(sunday.atTime(8, 20), h.nextAlarm(sunday.atTime(8, 13)))
        assertEquals(sunday.atTime(10, 0), h.nextAlarm(sunday.atTime(9, 55)))
        assertEquals(sunday.atTime(half8), h.nextAlarm(sunday.atTime(10, 0)))
        assertTrue(h.hadReminder(sunday.atTime(8, 10), sunday.atTime(8, 11)))
    }

    @Test fun `repeats stop when done, skipped, paused or switched off`() {
        val at = sunday.atTime(8, 3)
        assertNull(medicine(medicine.finished(sunday)).nextRepeat(at))
        assertNull(medicine(medicine.skipped(sunday)).nextRepeat(at))
        assertNull(medicine().copy(pauses = listOf(HabitPause(1, sunday, null))).nextRepeat(at))
        assertNull(HabitHistory(medicine.copy(remindersOn = false)).nextRepeat(at))
        assertNull(HabitHistory(medicine.copy(repeatMinutes = 0)).nextRepeat(at))
        assertNull(HabitHistory(medicine.copy(days = setOf(DayOfWeek.MONDAY))).nextRepeat(at))
    }

    @Test fun `snooze holds repeats back, but not the next reminder time`() {
        assertEquals(sunday.atTime(8, 20), medicine().nextAlarm(sunday.atTime(8, 1), sunday.atTime(8, 16)))
        assertEquals(sunday.atTime(half8), medicine().nextAlarm(sunday.atTime(20, 0), sunday.atTime(23, 0)))
    }

    @Test fun `repeats never pass midnight, and a later time takes over`() {
        val late = HabitHistory(medicine.copy(reminders = listOf(Reminder(time = LocalTime.of(23, 45)))))
        assertEquals(sunday.atTime(23, 55), late.nextAlarm(sunday.atTime(23, 45)))
        assertEquals(sunday.plusDays(1).atTime(23, 45), late.nextAlarm(sunday.atTime(23, 55)))
        val close = HabitHistory(medicine.copy(reminders = listOf(Reminder(time = LocalTime.of(8, 0)), Reminder(time = LocalTime.of(8, 15)))))
        assertEquals(sunday.atTime(8, 15), close.nextAlarm(sunday.atTime(8, 10)))
        assertEquals(sunday.atTime(8, 25), close.nextAlarm(sunday.atTime(8, 15)))
    }
}
