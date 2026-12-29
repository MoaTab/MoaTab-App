package com.moatab.app.ui.taskcreate

import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.apps.InstalledApp
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import java.net.URI
import java.net.URLEncoder

/** 웹뷰 작업 하나에 넣을 수 있는 URL(= 오버레이 창) 수. */
const val MAX_WEBVIEWS = 2

const val TITLE_MAX_LENGTH = 20

/** 화면 분할 위쪽 앱 비율의 범위와 기본값. 더 작은 칸은 시스템이 허용하지 않거나 분할을 끝낸다. */
const val MIN_SPLIT_RATIO = 0.25f
const val MAX_SPLIT_RATIO = 0.75f
const val DEFAULT_SPLIT_RATIO = 0.5f

enum class SplitSlot { TOP, BOTTOM }

/**
 * 앱 격자에서 앱을 누를 때: 이미 고른 앱이면 빼고(아래 앱이 위로 올라온다),
 * 아니면 먼저 비어 있는 칸(위 → 아래)에 넣는다. 둘 다 찼으면 그대로 둔다(최대 2개).
 */
fun TaskDraft.withToggledSplitApp(app: InstalledApp): TaskDraft = when {
    splitTop?.packageName == app.packageName -> copy(splitTop = splitBottom, splitBottom = null)
    splitBottom?.packageName == app.packageName -> copy(splitBottom = null)
    splitTop == null -> copy(splitTop = app)
    splitBottom == null -> copy(splitBottom = app)
    else -> this
}

/** 위·아래 앱을 서로 바꾼다. 비율은 그대로(위 칸 비율이 새 위 앱의 비율이 된다). */
fun TaskDraft.withSwappedSplitApps(): TaskDraft = copy(splitTop = splitBottom, splitBottom = splitTop)

/**
 * 앱을 [slot] 칸에 넣는다. 같은 앱이 다른 칸에 있으면 두 칸을 맞바꾸고,
 * 아니면 넣은 뒤 아직 비어 있는 칸(없으면 다른 칸)으로 선택을 옮긴다.
 */
fun TaskDraft.withSplitApp(slot: SplitSlot, app: InstalledApp): TaskDraft {
    val other = if (slot == SplitSlot.TOP) splitBottom else splitTop
    val current = if (slot == SplitSlot.TOP) splitTop else splitBottom
    val nextTop: InstalledApp?
    val nextBottom: InstalledApp?
    if (other?.packageName == app.packageName) {
        // 이미 다른 칸에 있다: 서로 바꾼다.
        nextTop = if (slot == SplitSlot.TOP) app else current
        nextBottom = if (slot == SplitSlot.TOP) current else app
    } else {
        nextTop = if (slot == SplitSlot.TOP) app else splitTop
        nextBottom = if (slot == SplitSlot.BOTTOM) app else splitBottom
    }
    val otherSlot = if (slot == SplitSlot.TOP) SplitSlot.BOTTOM else SplitSlot.TOP
    val otherEmpty = (if (otherSlot == SplitSlot.TOP) nextTop else nextBottom) == null
    return copy(
        splitTop = nextTop,
        splitBottom = nextBottom,
        splitActive = if (otherEmpty) otherSlot else slot,
    )
}

/** 작업 만들기 마법사가 모으는 값. 마지막 단계에서 저장할 때만 DB 엔티티로 바꾼다. */
data class TaskDraft(
    /** 프리미엄이면 웹뷰 개수 제한이 없다. */
    val premium: Boolean = false,
    val step: Int = 1,
    val type: TaskType? = null,
    val webViews: List<WebViewDraft> = emptyList(),
    /** 웹 화면을 고르는 브라우저를 열어 둔 상태. */
    val pickingWeb: Boolean = false,
    val title: String = "",
    val iconColor: Int = 0,
    /** 올린 아이콘 이미지의 내부 저장소 파일 이름. [iconKind] 가 IMAGE 일 때만 쓴다. */
    val iconImageFile: String? = null,
    /** 대표 아이콘 종류: COLOR = 첫 글자, IMAGE = 올린 이미지, GLYPH = 고른 그림([iconGlyph]). */
    val iconKind: IconKind = IconKind.COLOR,
    val iconGlyph: TaskGlyph? = null,
    val saving: Boolean = false,
    /** 고치는 중인 작업의 id. null 이면 새로 만든다. */
    val editingId: Long? = null,
    /** 화면 분할: 위·아래 앱, 지금 고르는 칸, 위쪽 앱이 차지하는 비율. */
    val splitTop: InstalledApp? = null,
    val splitBottom: InstalledApp? = null,
    val splitActive: SplitSlot = SplitSlot.TOP,
    val splitRatio: Float = DEFAULT_SPLIT_RATIO,
) {
    val appsReady: Boolean get() = splitTop != null && splitBottom != null

    /** 비어 있지 않은 칸이 모두 올바른 주소이고, 하나 이상 있을 때 다음으로 갈 수 있다. */
    val urlsReady: Boolean
        get() {
            val filled = webViews.filter { it.url.isNotBlank() }
            return filled.isNotEmpty() && filled.all { normalizeUrl(it.url) != null }
        }

    val canAddWebView: Boolean get() = premium || webViews.size < MAX_WEBVIEWS

    val canSave: Boolean get() = title.isNotBlank() && !saving

    /** 첫 글자 아이콘에 쓸 글자: 이름의 첫 글자, 없으면 주소(웹뷰)나 위쪽 앱(화면 분할)의 첫 글자. */
    val iconLetter: String
        get() {
            val source = title.trim().ifEmpty {
                if (type == TaskType.SPLIT) splitTop?.label.orEmpty()
                else webViews.firstOrNull { it.url.isNotBlank() }?.url.orEmpty().removeUrlScheme()
            }
            return source.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty()
        }
}

private fun String.removeUrlScheme(): String =
    trim().removePrefix("https://").removePrefix("http://").removePrefix("www.").removePrefix("m.")

data class WebViewDraft(
    val url: String = "",
    val display: OverlayDisplay = OverlayDisplay.BOTTOM_SHEET,
    /** 표시 형태마다 '큰 쪽 길이' 하나로 크기를 정한다(0.3~0.9). [placementFor] 참고. */
    val size: Float = DEFAULT_SIZE,
    /** 고른 웹 페이지 이름(없으면 주소의 호스트). */
    val title: String = "",
    /** 3단계에서 끌어 정한 위치·크기. null 이면 [display] 와 [size] 로 정한 기본 배치. */
    val placement: Placement? = null,
    /** 3단계에서 최소 크기 너머로 줄여 숨겨 둔 창. */
    val folded: Boolean = false,
    /** 창끼리 겹칠 때의 앞뒤. 클수록 앞. */
    val layer: Int = 0,
    /** 저장돼 있던 웹뷰의 id. 0 이면 새로 넣은 것. */
    val id: Long = 0,
) {
    /** 목록·칩에 보일 이름. */
    val label: String
        get() = title.ifBlank { url.removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/') }

    val effectivePlacement: Placement get() = placement ?: placementFor(display, size)

    companion object {
        const val MIN_SIZE = 0.3f
        const val MAX_SIZE = 0.9f
        const val DEFAULT_SIZE = 0.6f
    }
}

/** 가장 앞에 있는 창의 자리. 앞뒤 값이 같으면 뒤에 있는 것이 앞이다. 비었으면 0. */
fun List<WebViewDraft>.frontIndex(): Int = indices.reversed().maxByOrNull { this[it].layer } ?: 0

/** [index] 창을 가장 앞으로 올린 목록. */
fun List<WebViewDraft>.broughtToFront(index: Int): List<WebViewDraft> {
    if (index !in indices || index == frontIndex()) return this
    val top = this[frontIndex()].layer + 1
    return mapIndexed { i, view -> if (i == index) view.copy(layer = top) else view }
}

/** 화면 비율(0..1)로 나타낸 오버레이 창의 위치와 크기. */
data class Placement(val x: Float, val y: Float, val width: Float, val height: Float) {
    /** 드로어가 붙는 쪽: 창 가운데가 화면 오른쪽 절반에 있으면 오른쪽. 실행할 때도 같은 기준을 쓴다. */
    val onRight: Boolean get() = x + width / 2 > 0.5f

    /** 드로어를 가까운 가장자리에 붙인다. */
    fun snappedToEdge(): Placement = copy(x = if (onRight) 1f - width else 0f)
}

/** 드로어 위아래로 비우는 비율: 디자인 844dp 중 96dp. */
private const val DRAWER_INSET = 96f / 844f

/**
 * 표시 형태와 크기로 기본 위치를 정한다. 화면 비율로 저장해서 기기·회전이 바뀌어도 같은 배치가 된다.
 * - 바텀시트: 아래에 붙고 폭은 화면 전체, [size] 는 높이
 * - 드로어: 왼쪽 가장자리에 붙고 위아래를 조금 비운다. [size] 는 폭
 * - 팝업: 화면 가운데, [size] 는 가로·세로 비율
 */
fun placementFor(display: OverlayDisplay, size: Float): Placement = when (display) {
    OverlayDisplay.BOTTOM_SHEET -> Placement(x = 0f, y = 1f - size, width = 1f, height = size)
    OverlayDisplay.DRAWER -> Placement(x = 0f, y = DRAWER_INSET, width = size, height = 1f - 2 * DRAWER_INSET)
    OverlayDisplay.POPUP -> Placement(x = (1f - size) / 2f, y = (1f - size) / 2f, width = size, height = size)
}

/**
 * 입력한 주소를 정리한다. 스킴이 없으면 https 를 붙이고, 올바르지 않으면 null.
 * 도메인에는 점이 있어야 한다(localhost 같은 이름은 받지 않는다).
 */
fun normalizeUrl(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
    val withScheme =
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) trimmed
        else "https://$trimmed"
    val host = try {
        URI(withScheme).host
    } catch (_: Exception) {
        null
    }
    return if (host != null && host.contains('.') && !host.startsWith('.') && !host.endsWith('.')) withScheme else null
}

/** 웹 화면을 고를 때 처음 여는 페이지. 주소를 몰라도 여기서 검색해 찾아간다. */
const val WEB_START_URL = "https://www.google.com/"

/** 주소창에 쓴 글자로 열 페이지: 주소면 그대로, 아니면 검색 결과. 비어 있으면 null. */
fun addressBarUrl(input: String): String? {
    val query = input.trim()
    if (query.isEmpty()) return null
    return normalizeUrl(query) ?: "https://www.google.com/search?q=${URLEncoder.encode(query, "UTF-8")}"
}

/** 이미지나 그림이 비어 있으면 첫 글자 아이콘으로 저장한다. */
private fun TaskDraft.savedIconKind(): IconKind = when {
    iconKind == IconKind.IMAGE && iconImageFile != null -> IconKind.IMAGE
    iconKind == IconKind.GLYPH && iconGlyph != null -> IconKind.GLYPH
    else -> IconKind.COLOR
}

/** 저장용 엔티티로 바꾼다. 화면 분할은 웹뷰 목록이 비어 있다. */
fun TaskDraft.toEntities(now: Long): Pair<TaskEntity, List<TaskWebViewEntity>> {
    if (type == TaskType.SPLIT) {
        val top = requireNotNull(splitTop) { "위쪽 앱이 없어요" }
        val bottom = requireNotNull(splitBottom) { "아래쪽 앱이 없어요" }
        val task = TaskEntity(
            title = title.trim(),
            type = TaskType.SPLIT,
            iconKind = savedIconKind(),
            iconColor = iconColor,
            iconImageFile = iconImageFile.takeIf { iconKind == IconKind.IMAGE },
            iconGlyph = iconGlyph?.key.takeIf { iconKind == IconKind.GLYPH },
            splitTopPackage = top.packageName,
            splitTopLabel = top.label,
            splitBottomPackage = bottom.packageName,
            splitBottomLabel = bottom.label,
            splitRatio = splitRatio.coerceIn(MIN_SPLIT_RATIO, MAX_SPLIT_RATIO),
            createdAt = now,
        )
        return task to emptyList()
    }
    val task = TaskEntity(
        title = title.trim(),
        type = TaskType.WEBVIEW,
        iconKind = savedIconKind(),
        iconColor = iconColor,
        iconImageFile = iconImageFile.takeIf { iconKind == IconKind.IMAGE },
        iconGlyph = iconGlyph?.key.takeIf { iconKind == IconKind.GLYPH },
        createdAt = now,
    )
    val views = webViews
        .filter { it.url.isNotBlank() }
        .mapIndexed { index, draft ->
            val placement = draft.effectivePlacement
            TaskWebViewEntity(
                id = draft.id,
                taskId = 0, // 저장할 때 DAO 가 만들어진 작업 id 로 채운다.
                url = requireNotNull(normalizeUrl(draft.url)) { "올바르지 않은 주소: ${draft.url}" },
                display = draft.display,
                x = placement.x,
                y = placement.y,
                width = placement.width,
                height = placement.height,
                position = index,
                folded = draft.folded,
                layer = draft.layer,
            )
        }
    return task to views
}

/** 저장된 작업을 고칠 수 있게 마법사의 값으로 되돌린다. 배치 단계(3)에서 시작한다. */
fun TaskWithWebViews.toDraft(): TaskDraft = TaskDraft(
    step = 3,
    editingId = task.id,
    type = task.type,
    webViews = webViews.sortedBy { it.position }.map { view ->
        val longSide = if (view.display == OverlayDisplay.BOTTOM_SHEET) view.height else view.width
        WebViewDraft(
            id = view.id,
            url = view.url,
            display = view.display,
            size = longSide.coerceIn(WebViewDraft.MIN_SIZE, WebViewDraft.MAX_SIZE),
            placement = Placement(view.x, view.y, view.width, view.height),
            folded = view.folded,
            layer = view.layer,
        )
    },
    title = task.title,
    iconColor = task.iconColor,
    iconImageFile = task.iconImageFile,
    iconKind = task.iconKind,
    iconGlyph = TaskGlyph.entries.firstOrNull { it.key == task.iconGlyph },
    splitTop = task.splitTopPackage?.let { InstalledApp(it, task.splitTopLabel.orEmpty()) },
    splitBottom = task.splitBottomPackage?.let { InstalledApp(it, task.splitBottomLabel.orEmpty()) },
    splitRatio = task.splitRatio ?: DEFAULT_SPLIT_RATIO,
)
