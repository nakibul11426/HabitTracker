package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MarkingTest {
    private val today = LocalDate.of(2026, 12, 24)
    private val yesterday = today.minusDays(1)
    private val habit = Habit(id = 1, name = "Walk", createdOn = today.minusDays(9))
    private val h = HabitHistory(habit, (2L..4L).map { today.minusDays(it) }.associateWith { habit.finished(it) })

    @Test fun `yesterday stays open until noon`() {
        assertEquals(yesterday, openYesterday(today.atTime(0, 0)))
        assertEquals(yesterday, openYesterday(today.atTime(11, 59)))
        assertNull(openYesterday(today.atTime(12, 0)))
    }

    @Test fun `only today and an open yesterday can be marked`() {
        assertTrue(h.canMark(today, today, null))
        assertTrue(h.canMark(yesterday, today, yesterday))
        assertFalse(h.canMark(yesterday, today, null))
        assertFalse(h.canMark(today.minusDays(2), today, yesterday))
        assertFalse(h.canMark(today.plusDays(1), today, yesterday))
    }

    @Test fun `days that were not due can't be marked`() {
        assertFalse(h.copy(pauses = listOf(HabitPause(1, yesterday, null))).canMark(today, today, yesterday))
        assertFalse(h.copy(habit = habit.copy(days = setOf(today.dayOfWeek))).canMark(yesterday, today, yesterday))
        assertFalse(HabitHistory(habit.copy(createdOn = today)).canMark(yesterday, today, yesterday))
    }

    @Test fun `a forgotten yesterday ends the streak only after noon`() {
        assertEquals(3, h.streak(today, yesterday).current)
        assertEquals(0, h.streak(today, null).current)
        val marked = h.copy(logs = h.logs + (yesterday to habit.finished(yesterday)))
        assertEquals(4, marked.streak(today, null).current)
    }
}
