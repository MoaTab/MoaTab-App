package com.moatab.app.icon

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskIconStoreTest {
    @Test
    fun crop_landscapeCutsSidesEvenly() {
        assertEquals(SquareCrop(left = 100, top = 0, size = 200), centerSquareCrop(400, 200))
    }

    @Test
    fun crop_portraitCutsTopAndBottomEvenly() {
        assertEquals(SquareCrop(left = 0, top = 150, size = 100), centerSquareCrop(100, 400))
    }

    @Test
    fun crop_squareKeepsEverything() {
        assertEquals(SquareCrop(0, 0, 300), centerSquareCrop(300, 300))
    }

    @Test
    fun sampleSize_staysOneForSmallImages() {
        assertEquals(1, sampleSizeFor(800, 600, 1024))
        assertEquals(1, sampleSizeFor(1024, 1024, 1024))
    }

    @Test
    fun sampleSize_halvesWhileLongSideStaysAtLeastTarget() {
        assertEquals(2, sampleSizeFor(2048, 1500, 1024))
        assertEquals(4, sampleSizeFor(4000, 3000, 1024))
        assertEquals(8, sampleSizeFor(8192, 6000, 1024))
    }
}
