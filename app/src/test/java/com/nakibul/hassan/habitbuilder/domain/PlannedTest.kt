package com.nakibul.hassan.habitbuilder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlannedTest {
    private val today = LocalDate.of(2026, 12, 24)
    private val noon = today.atTime(12, 0)
    private val planned = Planned(noon, boot = 7, elapsed = 1_000_000)
    private fun after(minutes: Long) = planned.elapsed + minutes * 60_000

    @Test fun `an alarm that never came is noticed after the grace time`() {
        assertFalse(planned.neverCame(noon, 7, after(0), 15))
        assertFalse(planned.neverCame(noon.plusMinutes(14), 7, after(14), 15))
        assertTrue(planned.neverCame(noon.plusMinutes(15), 7, after(15), 15))
        assertTrue(planned.neverCame(noon.plusDays(2), 7, after(2880), 15))
    }

    @Test fun `a changed clock is not a missed reminder`() {
        // The user moved the clock three hours forward a minute after the alarm was set for noon.
        assertFalse(planned.neverCame(noon.plusHours(2), 7, after(-59), 15))
        // Moved back: noon is still to come.
        assertFalse(planned.neverCame(noon.minusHours(1), 7, after(60), 15))
    }

    @Test fun `after a restart it stays quiet`() {
        assertFalse(planned.neverCame(noon.plusHours(3), 8, 60_000, 15))
        assertFalse(planned.neverCame(noon.plusHours(3), 8, after(180), 15))
    }

    @Test fun `pip says which reminder it was`() {
        assertEquals("My 12:00 PM reminder didn’t get through. Your phone may have stopped me.", missedText(noon, today, "12:00 PM"))
        assertEquals("My 12:00 PM reminder yesterday didn’t get through. Your phone may have stopped me.", missedText(noon, today.plusDays(1), "12:00 PM"))
        assertEquals("My last reminder didn’t get through. Your phone may have stopped me.", missedText(noon, today.plusDays(4), "12:00 PM"))
    }
}
