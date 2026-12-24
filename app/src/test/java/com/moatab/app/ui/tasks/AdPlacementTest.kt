package com.moatab.app.ui.tasks

import org.junit.Assert.assertEquals
import org.junit.Test

class AdPlacementTest {
    @Test
    fun adGoesBetweenGroups_onceFourRowsAreShown() {
        assertEquals(setOf(1, 2), adPositions(listOf(2, 3, 5, 1)))
    }

    @Test
    fun collapsedGroups_countAsOneRowEach() {
        assertEquals(setOf(3, 7), adPositions(List(10) { 1 }))
    }

    @Test
    fun fewRows_keepASingleAdAtTheEnd() {
        assertEquals(setOf(1), adPositions(listOf(1, 2)))
        assertEquals(setOf(0), adPositions(listOf(9)))
        assertEquals(emptySet<Int>(), adPositions(emptyList()))
    }
}
