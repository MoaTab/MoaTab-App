package com.moatab.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickBarLogicTest {

    @Test
    fun railLabel_keepsAtMostFourCharacters() {
        assertEquals("유튜브", railLabel("유튜브 쇼츠"))
        assertEquals("가나다라", railLabel("가나다라마"))
        assertEquals("게임", railLabel("게임"))
    }

    @Test
    fun railLabel_trimsWhitespaceFirst() {
        assertEquals("쇼츠", railLabel("  쇼츠 "))
    }

    @Test
    fun clampBarOffset_keepsBarInsideArea() {
        assertEquals(100, clampBarOffset(100, areaHeight = 2000, height = 200))
        assertEquals(900, clampBarOffset(5000, areaHeight = 2000, height = 200))
        assertEquals(-900, clampBarOffset(-5000, areaHeight = 2000, height = 200))
        assertEquals(0, clampBarOffset(300, areaHeight = 200, height = 400))
    }
}
