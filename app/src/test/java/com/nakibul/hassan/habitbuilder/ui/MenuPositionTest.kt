package com.nakibul.hassan.habitbuilder.ui

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.nakibul.hassan.habitbuilder.ui.component.MenuPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuPositionTest {
    private val window = IntSize(1000, 2000)
    private val menu = IntSize(700, 900)
    private var origin = TransformOrigin.Center
    private fun open(anchor: IntRect, size: IntSize = menu) =
        MenuPosition(20) { origin = it }.calculatePosition(anchor, window, LayoutDirection.Ltr, size)

    @Test fun `opens under a button at the top and grows from its corner`() {
        val at = open(IntRect(850, 100, 950, 200))
        assertEquals(190, at.y)
        assertEquals(270, at.x)
        assertEquals(0f, origin.pivotFractionY)
        assertTrue(origin.pivotFractionX > .85f)
    }

    @Test fun `opens over a button at the bottom and grows upwards`() {
        assertEquals(810, open(IntRect(850, 1700, 950, 1800)).y)
        assertEquals(1f, origin.pivotFractionY)
    }

    @Test fun `stays on a small screen`() {
        val at = open(IntRect(0, 900, 100, 1000), IntSize(1200, 1900))
        assertEquals(0, at.x)
        assertEquals(100, at.y)
    }
}
