package com.moatab.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickBarLogicTest {

    @Test
    fun barSizes_smallScaleShrinksGraphicsAndTextButNotTouchArea() {
        val small = barSizes(0.7f)
        assertEquals(48f, small.cell, 0f)
        assertEquals(52f, small.width, 0f)
        assertEquals(7.7f, small.label, 0.01f)
        assertEquals(30.8f, small.icon, 0.01f)
    }

    @Test
    fun barSizes_largeScaleGrowsEverything() {
        val large = barSizes(1.3f)
        assertEquals(62.4f, large.cell, 0.01f)
        assertEquals(83.2f, large.width, 0.01f)
        assertEquals(14.3f, large.label, 0.01f)
    }

    @Test
    fun clampBarOffset_keepsBarInsideArea() {
        assertEquals(100, clampBarOffset(100, areaHeight = 2000, height = 200))
        assertEquals(900, clampBarOffset(5000, areaHeight = 2000, height = 200))
        assertEquals(-900, clampBarOffset(-5000, areaHeight = 2000, height = 200))
        assertEquals(0, clampBarOffset(300, areaHeight = 200, height = 400))
    }
}
