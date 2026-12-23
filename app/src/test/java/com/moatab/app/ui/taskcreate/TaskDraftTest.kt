package com.moatab.app.ui.taskcreate

import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskDraftTest {

    @Test
    fun normalizeUrl_addsHttpsWhenSchemeMissing() {
        assertEquals("https://m.youtube.com/shorts", normalizeUrl("m.youtube.com/shorts"))
        assertEquals("http://example.com", normalizeUrl(" http://example.com "))
    }

    @Test
    fun addressBarUrl_opensAddressOrSearches() {
        assertEquals("https://m.youtube.com/shorts", addressBarUrl("m.youtube.com/shorts"))
        assertEquals("https://www.google.com/search?q=%EC%9C%A0%ED%8A%9C%EB%B8%8C+%EC%87%BC%EC%B8%A0", addressBarUrl(" 유튜브 쇼츠 "))
        assertNull(addressBarUrl("  "))
    }

    @Test
    fun normalizeUrl_rejectsBadInput() {
        assertNull(normalizeUrl(""))
        assertNull(normalizeUrl("   "))
        assertNull(normalizeUrl("hello world.com"))
        assertNull(normalizeUrl("localhost"))
        assertNull(normalizeUrl("https://"))
    }

    @Test
    fun placement_bottomSheetSticksToBottomFullWidth() {
        val p = placementFor(OverlayDisplay.BOTTOM_SHEET, 0.6f)
        assertEquals(0f, p.x, EPS)
        assertEquals(0.4f, p.y, EPS)
        assertEquals(1f, p.width, EPS)
        assertEquals(0.6f, p.height, EPS)
    }

    @Test
    fun placement_drawerSticksToLeftWithInsets() {
        val p = placementFor(OverlayDisplay.DRAWER, 0.7f)
        val inset = 96f / 844f
        assertEquals(0f, p.x, EPS)
        assertEquals(inset, p.y, EPS)
        assertEquals(0.7f, p.width, EPS)
        assertEquals(1f - 2 * inset, p.height, EPS)
    }

    @Test
    fun placement_snapsToNearestEdge() {
        assertEquals(0f, Placement(0.1f, 0.1f, 0.6f, 0.5f).snappedToEdge().x, EPS)
        assertEquals(0.4f, Placement(0.3f, 0.1f, 0.6f, 0.5f).snappedToEdge().x, EPS)
        // 기본 드로어는 왼쪽, 폭이 화면 전체여도 왼쪽으로 본다.
        assertEquals(false, placementFor(OverlayDisplay.DRAWER, 0.9f).onRight)
        assertEquals(false, Placement(0f, 0f, 1f, 1f).onRight)
    }

    @Test
    fun placement_popupIsCentered() {
        val p = placementFor(OverlayDisplay.POPUP, 0.5f)
        assertEquals(0.25f, p.x, EPS)
        assertEquals(0.25f, p.y, EPS)
        assertEquals(0.5f, p.width, EPS)
        assertEquals(0.5f, p.height, EPS)
    }

    @Test
    fun urlsReady_needsOneValidUrlAndNoInvalidOnes() {
        assertFalse(TaskDraft().urlsReady)
        assertTrue(TaskDraft(webViews = listOf(WebViewDraft("example.com"))).urlsReady)
        // 빈 칸은 무시한다.
        assertTrue(TaskDraft(webViews = listOf(WebViewDraft("example.com"), WebViewDraft(""))).urlsReady)
        assertFalse(TaskDraft(webViews = listOf(WebViewDraft("example.com"), WebViewDraft("nope"))).urlsReady)
    }

    @Test
    fun toEntities_dropsBlankRowsKeepsOrderAndStoresRatios() {
        val draft = TaskDraft(
            title = "  쇼츠 ",
            iconColor = 2,
            webViews = listOf(
                WebViewDraft("m.youtube.com/shorts", OverlayDisplay.BOTTOM_SHEET, 0.6f),
                WebViewDraft("", OverlayDisplay.POPUP, 0.5f),
                WebViewDraft("https://example.com", OverlayDisplay.DRAWER, 0.5f),
            ),
        )
        val (task, views) = draft.toEntities(now = 123L)

        assertEquals("쇼츠", task.title)
        assertEquals(TaskType.WEBVIEW, task.type)
        assertEquals(2, task.iconColor)
        assertEquals(123L, task.createdAt)
        assertEquals(2, views.size)
        assertEquals("https://m.youtube.com/shorts", views[0].url)
        assertEquals(0, views[0].position)
        assertEquals(0.4f, views[0].y, EPS)
        assertEquals(OverlayDisplay.DRAWER, views[1].display)
        assertEquals(1, views[1].position)
        assertEquals(0f, views[1].x, EPS)
    }

    private companion object {
        const val EPS = 1e-6f
    }
}

class TaskDraftIconTest {
    private fun webDraft(url: String = "m.youtube.com/shorts") = TaskDraft(
        type = com.moatab.app.data.local.TaskType.WEBVIEW,
        title = "쇼츠",
        webViews = listOf(WebViewDraft(url = url)),
    )

    @org.junit.Test
    fun glyphKind_isSavedWithItsKey() {
        val draft = webDraft().copy(
            iconKind = com.moatab.app.data.local.IconKind.GLYPH,
            iconGlyph = com.moatab.app.data.local.TaskGlyph.MUSIC,
        )
        val (task, _) = draft.toEntities(now = 1)
        org.junit.Assert.assertEquals(com.moatab.app.data.local.IconKind.GLYPH, task.iconKind)
        org.junit.Assert.assertEquals("music", task.iconGlyph)
    }

    @org.junit.Test
    fun imageKindWithoutFile_fallsBackToLetter() {
        val draft = webDraft().copy(iconKind = com.moatab.app.data.local.IconKind.IMAGE, iconImageFile = null)
        val (task, _) = draft.toEntities(now = 1)
        org.junit.Assert.assertEquals(com.moatab.app.data.local.IconKind.COLOR, task.iconKind)
    }

    @org.junit.Test
    fun unusedImageFile_isNotSavedWhenAnotherIconIsChosen() {
        val draft = webDraft().copy(iconKind = com.moatab.app.data.local.IconKind.COLOR, iconImageFile = "a.png")
        val (task, _) = draft.toEntities(now = 1)
        org.junit.Assert.assertNull(task.iconImageFile)
    }

    @org.junit.Test
    fun iconLetter_prefersTitleThenHost() {
        org.junit.Assert.assertEquals("쇼", webDraft().iconLetter)
        org.junit.Assert.assertEquals("Y", webDraft().copy(title = "").iconLetter)
    }
}

class WebViewDraftTest {
    @org.junit.Test
    fun label_prefersTitleThenHost() {
        org.junit.Assert.assertEquals("뉴스", WebViewDraft(url = "https://m.news.example.com/a", title = "뉴스").label)
        org.junit.Assert.assertEquals("m.news.example.com", WebViewDraft(url = "https://m.news.example.com/a").label)
    }

    @org.junit.Test
    fun draggedPlacement_isSavedInsteadOfDefault() {
        val moved = Placement(0.1f, 0.2f, 0.5f, 0.4f)
        val draft = TaskDraft(webViews = listOf(WebViewDraft(url = "example.com", placement = moved)))
        val (_, views) = draft.toEntities(now = 1)
        org.junit.Assert.assertEquals(0.1f, views[0].x, 1e-6f)
        org.junit.Assert.assertEquals(0.2f, views[0].y, 1e-6f)
        org.junit.Assert.assertEquals(0.5f, views[0].width, 1e-6f)
    }

    @org.junit.Test
    fun canAddWebView_stopsAtThree() {
        val three = TaskDraft(webViews = List(3) { WebViewDraft(url = "example.com") })
        org.junit.Assert.assertFalse(three.canAddWebView)
        org.junit.Assert.assertTrue(TaskDraft().canAddWebView)
    }

    @Test
    fun toDraft_keepsSavedValuesForEditing() {
        val (task, views) = TaskDraft(
            type = TaskType.WEBVIEW,
            title = "검색",
            webViews = listOf(
                WebViewDraft(url = "https://google.com", display = OverlayDisplay.DRAWER, placement = Placement(0f, 0.2f, 0.5f, 0.6f)),
            ),
        ).toEntities(now = 1L)

        val draft = TaskWithWebViews(task.copy(id = 7), views).toDraft()

        assertEquals(3, draft.step)
        assertEquals(7L, draft.editingId)
        assertEquals("검색", draft.title)
        assertEquals(views, draft.toEntities(now = 2L).second)
    }
}
