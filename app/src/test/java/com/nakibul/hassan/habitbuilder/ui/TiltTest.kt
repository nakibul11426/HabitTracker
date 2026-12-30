package com.nakibul.hassan.habitbuilder.ui

import com.nakibul.hassan.habitbuilder.ui.component.tiltStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltTest {
    /** [frames] of [millis], with the list moving at [speed] dp in a millisecond. */
    private fun scroll(from: Float, speed: Float, millis: Float, frames: Int) =
        (1..frames).fold(from) { a, _ -> tiltStep(a, speed * millis, millis) }

    @Test fun `leans with the scroll and never too far`() {
        assertTrue(scroll(0f, 1.2f, 16f, 20) in 4f..5f)
        assertTrue(scroll(0f, -1.2f, 16f, 20) in -5f..-4f)
        assertTrue(scroll(0f, 50f, 16f, 100) <= 10f)
    }

    @Test fun `lies flat again when the list stops`() = assertTrue(scroll(10f, 0f, 16f, 40) < .05f)

    @Test fun `looks the same on a faster screen`() =
        assertEquals(scroll(0f, 1f, 16f, 10), scroll(0f, 1f, 8f, 20), .01f)
}
