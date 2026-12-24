package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GuideTest {
    private val today = LocalDate.of(2026, 12, 24)

    private fun habit(id: Long, name: String, vararg doneDaysAgo: Int, skipped: Boolean = false): HabitHistory {
        val h = Habit(id = id, name = name, createdOn = today.minusDays(40))
        val done = doneDaysAgo.map { today.minusDays(it.toLong()) }.associateWith { h.finished(it) }
        return HabitHistory(h, if (skipped) done + (today to h.skipped(today)) else done)
    }

    private fun say(vararg h: HabitHistory, hour: Int = 9) = guideSay(h.toList(), today, hour)

    @Test fun `the plant grows with good days and a missed day never shrinks it`() {
        assertEquals(Growth.SEED, Growth.after(0))
        assertEquals(Growth.SPROUT, Growth.after(3))
        assertEquals(Growth.LEAVES, Growth.after(20))
        assertEquals(Growth.FLOWER, Growth.after(400))
        // Two habits on the same day are one good day. Gaps don't matter.
        assertEquals(3, listOf(habit(1, "Walk", 1, 9), habit(2, "Read", 1, 30)).goodDays())
    }

    @Test fun `pip suggests the first open habit`() {
        assertEquals(Say(Mood.HELLO, "Good morning! Walk first?"), say(habit(1, "Walk", 1)))
        assertEquals("There’s still time. Walk?", say(habit(1, "Walk", 1), hour = 21).text)
        assertEquals("1 done, 2 to go. Read next?", say(habit(1, "Walk", 0), habit(2, "Read"), habit(3, "Water")).text)
        assertEquals("Almost there! Only Read left.", say(habit(1, "Walk", 0), habit(2, "Read")).text)
    }

    @Test fun `a missed day is a new start`() {
        assertEquals(Say(Mood.AGAIN, "New day, fresh start. Walk first?"), say(habit(1, "Walk", 5)))
        assertEquals(Mood.HELLO, say(habit(1, "Walk", 5), habit(2, "Read", 1)).mood)
    }

    @Test fun `finished, free and skipped days`() {
        assertEquals(Mood.HAPPY, say(habit(1, "Walk", 0)).mood)
        assertEquals(Mood.SLEEPY, say(habit(1, "Walk", 0), hour = 21).mood)
        assertEquals(Mood.CALM, say().mood)
        assertEquals(Mood.CALM, say(habit(1, "Walk", 1, skipped = true)).mood)
    }

    @Test fun `the party waits for the last habit`() {
        assertNull(celebration(listOf(habit(1, "Walk", 0), habit(2, "Read")), today, null))
        assertNull(celebration(listOf(habit(1, "Walk", skipped = true)), today, null))
        assertNull(celebration(emptyList(), today, null))
        val party = celebration(listOf(habit(1, "Walk", 0, 1), habit(2, "Read", skipped = true)), today, null)!!
        assertEquals(1, party.done)
        assertEquals(2, party.streak)
        assertFalse(party.grew)
        assertEquals("1 habit done. 1 more good day and I’ll grow.", party.text)
    }

    @Test fun `pip says when it grew`() {
        assertTrue(Celebration(2, 3, 3).grew)
        assertEquals("2 habits done. Look, I grew!", Celebration(2, 3, 3).text)
        assertEquals("2 habits done. Look, I’m in bloom!", Celebration(2, 3, 30).text)
        assertEquals("2 habits done. I bloom because of you.", Celebration(2, 3, 31).text)
    }
}
