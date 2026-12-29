package com.moatab.app.data

import com.moatab.app.data.local.TaskGroupEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupPositionTest {
    private fun group(position: Int) = TaskGroupEntity(name = "g$position", position = position)

    @Test
    fun startsAtZero() = assertEquals(0, nextGroupPosition(emptyList()))

    @Test
    fun goesAfterTheLastEvenWithGaps() = assertEquals(6, nextGroupPosition(listOf(group(2), group(5))))
}
