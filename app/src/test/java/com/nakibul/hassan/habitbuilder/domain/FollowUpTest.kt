package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class FollowUpTest {
    private val at = Instant.parse("2026-12-24T08:15:00Z")
    private val snooze = FollowUp(7, LocalDate.of(2026, 12, 24), at, snoozed = true)

    @Test fun `a snooze is the same after saving and loading`() {
        assertEquals(snooze, FollowUp.decode(snooze.encode()))
        assertNull(FollowUp.decode("damaged"))
        assertNull(FollowUp.decode("7|2026-12-24|soon|true"))
    }

    @Test fun `a missed snooze is shown up to two hours late`() {
        assertFalse(snooze.isDue(at.minusSeconds(1)))
        assertTrue(snooze.isDue(at))
        assertFalse(snooze.isStale(at.plusSeconds(2 * 3600)))
        assertTrue(snooze.isStale(at.plusSeconds(2 * 3600 + 1)))
    }

    @Test fun `a habit can only be marked today`() {
        val today = LocalDate.of(2026, 12, 24)
        val habit = Habit(id = 1, name = "Walk", createdOn = today.minusDays(9))
        val h = HabitHistory(habit, mapOf(today.minusDays(1) to habit.finished(today.minusDays(1))))
        assertTrue(h.canMark(today, today))
        assertFalse(h.canMark(today.minusDays(1), today))
        assertFalse(h.canMark(today.minusDays(2), today))
        assertFalse(h.canMark(today.plusDays(1), today))
        assertFalse(h.copy(pauses = listOf(HabitPause(1, today, null))).canMark(today, today))
        assertFalse(h.copy(habit = habit.copy(days = setOf(today.plusDays(1).dayOfWeek))).canMark(today, today))
    }
}
