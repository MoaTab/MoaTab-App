package com.moatab.app.ui.taskcreate

import org.junit.Assert.assertEquals
import org.junit.Test

class SaveAdTest {
    @Test
    fun showsAdAfterSave_everyThirdSave() {
        assertEquals(listOf(3, 6), (0..7).filter(::showsAdAfterSave))
    }
}
