package com.nakibul.hassan.habitbuilder.ui

import com.nakibul.hassan.habitbuilder.ui.component.HabitIcons
import com.nakibul.hassan.habitbuilder.ui.habitform.FirstHabits
import com.nakibul.hassan.habitbuilder.ui.habitform.HabitLibrary
import com.nakibul.hassan.habitbuilder.ui.habitform.guessIcon
import com.nakibul.hassan.habitbuilder.ui.habitform.searchPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresetsTest {
    private val presets = HabitLibrary.flatMap { it.second }
    private val keys = HabitIcons.groups.flatMap { it.second }.map { it.key }

    @Test fun `every ready-made habit has its own name and a real icon`() {
        assertEquals(presets.size, presets.map { it.name }.toSet().size)
        assertEquals(emptyList<String>(), presets.map { it.icon }.filter { it !in keys })
        assertEquals(3, FirstHabits.size)
    }

    @Test fun `icons saved by the first version still exist`() {
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(emptyList<String>(), listOf("book", "drop", "pulse", "moon", "sun", "list").filter { it !in keys })
    }

    @Test fun `search looks at the start of words first`() {
        assertEquals(listOf("Drink water"), searchPresets(" WATER ").map { it.name })
        assertEquals(listOf("Reading"), searchPresets("read").map { it.name })
        assertEquals(listOf("Less screen time"), searchPresets("creen").map { it.name })
        assertEquals(emptyList<String>(), searchPresets("  ").map { it.name })
        assertEquals(emptyList<String>(), searchPresets("xyz").map { it.name })
    }

    @Test fun `typed names get a fitting icon`() {
        assertEquals("pray", guessIcon("Morning prayer"))
        assertEquals("stretch", guessIcon("Stretching"))
        assertEquals("child", guessIcon("Play with kids"))
        assertEquals("plant", guessIcon("water-free PLANTS".substringAfter(" ")))
        assertEquals("dog", guessIcon("Walk the dog"))
        assertNull(guessIcon("Catch up"))
        assertNull(guessIcon("Wrestle"))
        assertNull(guessIcon(""))
    }
}
