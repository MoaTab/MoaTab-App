package com.moatab.app.ui.taskcreate

import com.moatab.app.apps.InstalledApp
import com.moatab.app.apps.filterByQuery
import com.moatab.app.data.local.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitDraftTest {
    private val youtube = InstalledApp("com.google.android.youtube", "YouTube")
    private val game = InstalledApp("com.example.idle", "방치형 게임")

    @Test
    fun firstPick_fillsTopThenMovesToBottom() {
        val draft = TaskDraft().withSplitApp(SplitSlot.TOP, youtube)
        assertEquals(youtube, draft.splitTop)
        assertNull(draft.splitBottom)
        assertEquals(SplitSlot.BOTTOM, draft.splitActive)
        assertFalse(draft.appsReady)
    }

    @Test
    fun secondPick_makesAppsReady() {
        val draft = TaskDraft().withSplitApp(SplitSlot.TOP, youtube).withSplitApp(SplitSlot.BOTTOM, game)
        assertEquals(youtube, draft.splitTop)
        assertEquals(game, draft.splitBottom)
        assertTrue(draft.appsReady)
    }

    @Test
    fun pickingTheSameAppInOtherSlot_swapsSlots() {
        val draft = TaskDraft()
            .withSplitApp(SplitSlot.TOP, youtube)
            .withSplitApp(SplitSlot.BOTTOM, game)
            .withSplitApp(SplitSlot.TOP, game)
        assertEquals(game, draft.splitTop)
        assertEquals(youtube, draft.splitBottom)
    }

    @Test
    fun filterByQuery_matchesLabelOrPackageIgnoringCase() {
        val apps = listOf(youtube, game)
        assertEquals(apps, apps.filterByQuery("  "))
        assertEquals(listOf(youtube), apps.filterByQuery("tube"))
        assertEquals(listOf(game), apps.filterByQuery("example.IDLE"))
        assertEquals(listOf(game), apps.filterByQuery("방치"))
    }

    @Test
    fun splitDraft_toEntitiesKeepsAppsAndClampsRatio() {
        val draft = TaskDraft(type = TaskType.SPLIT, title = " 쇼츠 ", splitRatio = 0.95f)
            .withSplitApp(SplitSlot.TOP, youtube)
            .withSplitApp(SplitSlot.BOTTOM, game)
        val (task, views) = draft.toEntities(now = 1L)
        assertEquals(TaskType.SPLIT, task.type)
        assertEquals("쇼츠", task.title)
        assertEquals(youtube.packageName, task.splitTopPackage)
        assertEquals(game.label, task.splitBottomLabel)
        assertEquals(MAX_SPLIT_RATIO, task.splitRatio!!, 0.0001f)
        assertTrue(views.isEmpty())
    }
}

class SplitToggleTest {
    private val a = InstalledApp("a", "A")
    private val b = InstalledApp("b", "B")
    private val c = InstalledApp("c", "C")

    @Test
    fun toggle_fillsTopThenBottomAndIgnoresThird() {
        val draft = TaskDraft().withToggledSplitApp(a).withToggledSplitApp(b).withToggledSplitApp(c)
        assertEquals(a, draft.splitTop)
        assertEquals(b, draft.splitBottom)
    }

    @Test
    fun toggle_removingTopMovesBottomUp() {
        val draft = TaskDraft().withToggledSplitApp(a).withToggledSplitApp(b).withToggledSplitApp(a)
        assertEquals(b, draft.splitTop)
        assertNull(draft.splitBottom)
    }

    @Test
    fun swap_exchangesTopAndBottom() {
        val draft = TaskDraft().withToggledSplitApp(a).withToggledSplitApp(b).withSwappedSplitApps()
        assertEquals(b, draft.splitTop)
        assertEquals(a, draft.splitBottom)
    }
}
