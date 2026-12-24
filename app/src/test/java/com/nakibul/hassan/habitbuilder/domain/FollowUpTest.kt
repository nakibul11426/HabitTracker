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
}
