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
}
