package com.moatab.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowRectTest {
    @Test
    fun ratios_becomePixels() {
        val rect = windowRect(0.1f, 0.5f, 0.8f, 0.4f, 1000, 2000)
        assertEquals(WindowRect(100, 1000, 800, 800), rect)
    }

    @Test
    fun rect_isClampedInsideScreen() {
        val rect = windowRect(0.9f, 0.9f, 0.5f, 0.5f, 1000, 2000)
        assertEquals(WindowRect(500, 1000, 500, 1000), rect)
    }

    @Test
    fun outOfRangeRatios_areClamped() {
        val rect = windowRect(-1f, 2f, 2f, -1f, 1000, 2000)
        assertEquals(1000, rect.width)
        assertEquals(1, rect.height)
        assertEquals(0, rect.x)
    }
}

class WindowRectDragTest {
    private val rect = WindowRect(100, 200, 400, 600)

    @Test
    fun resize_growsAndClampsToScreen() {
        assertEquals(WindowRect(100, 200, 500, 700), resized(rect, 100, 100, 160, 160, 1000, 2000))
        assertEquals(WindowRect(100, 200, 900, 1800), resized(rect, 5000, 5000, 160, 160, 1000, 2000))
    }

    @Test
    fun resize_keepsMinimum() {
        assertEquals(WindowRect(100, 200, 160, 160), resized(rect, -1000, -1000, 160, 160, 1000, 2000))
    }

    @Test
    fun move_clampsInsideScreen() {
        assertEquals(WindowRect(150, 250, 400, 600), moved(rect, 50, 50, 1000, 2000))
        assertEquals(WindowRect(0, 0, 400, 600), moved(rect, -999, -999, 1000, 2000))
        assertEquals(WindowRect(600, 1400, 400, 600), moved(rect, 999, 9999, 1000, 2000))
    }
}
