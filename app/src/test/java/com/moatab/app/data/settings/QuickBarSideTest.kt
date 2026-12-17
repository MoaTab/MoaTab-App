package com.moatab.app.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickBarSideTest {
    @Test
    fun fromKey_readsSavedValue() {
        assertEquals(QuickBarSide.LEFT, QuickBarSide.fromKey("left"))
        assertEquals(QuickBarSide.RIGHT, QuickBarSide.fromKey("right"))
    }

    @Test
    fun fromKey_defaultsToRight() {
        assertEquals(QuickBarSide.RIGHT, QuickBarSide.fromKey(null))
        assertEquals(QuickBarSide.RIGHT, QuickBarSide.fromKey("top"))
    }
}
