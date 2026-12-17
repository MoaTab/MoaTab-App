package com.moatab.app.ui.taskcreate

import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import java.net.URI

/** 웹뷰 작업 하나에 넣을 수 있는 URL(= 오버레이 창) 수. */
const val MAX_WEBVIEWS = 3

const val TITLE_MAX_LENGTH = 20

/** 작업 만들기 마법사가 모으는 값. 마지막 단계에서 저장할 때만 DB 엔티티로 바꾼다. */
data class TaskDraft(
    val step: Int = 1,
    val type: TaskType? = null,
    val webViews: List<WebViewDraft> = listOf(WebViewDraft()),
    val title: String = "",
    val iconColor: Int = 0,
    val saving: Boolean = false,
) {
    /** 비어 있지 않은 칸이 모두 올바른 주소이고, 하나 이상 있을 때 다음으로 갈 수 있다. */
    val urlsReady: Boolean
        get() {
            val filled = webViews.filter { it.url.isNotBlank() }
            return filled.isNotEmpty() && filled.all { normalizeUrl(it.url) != null }
        }

    val canSave: Boolean get() = title.isNotBlank() && !saving
}

data class WebViewDraft(
    val url: String = "",
    val display: OverlayDisplay = OverlayDisplay.BOTTOM_SHEET,
    /** 표시 형태마다 '큰 쪽 길이' 하나로 크기를 정한다(0.3~0.9). [placementFor] 참고. */
    val size: Float = DEFAULT_SIZE,
) {
    companion object {
        const val MIN_SIZE = 0.3f
        const val MAX_SIZE = 0.9f
        const val DEFAULT_SIZE = 0.6f
    }
}

/** 화면 비율(0..1)로 나타낸 오버레이 창의 위치와 크기. */
data class Placement(val x: Float, val y: Float, val width: Float, val height: Float)

/**
 * 표시 형태와 크기로 기본 위치를 정한다. 화면 비율로 저장해서 기기·회전이 바뀌어도 같은 배치가 된다.
 * - 바텀시트: 아래에 붙고 폭은 화면 전체, [size] 는 높이
 * - 드로어: 오른쪽 가장자리에 붙고 높이는 화면 전체, [size] 는 폭
 * - 팝업: 화면 가운데, [size] 는 가로·세로 비율
 */
fun placementFor(display: OverlayDisplay, size: Float): Placement = when (display) {
    OverlayDisplay.BOTTOM_SHEET -> Placement(x = 0f, y = 1f - size, width = 1f, height = size)
    OverlayDisplay.DRAWER -> Placement(x = 1f - size, y = 0f, width = size, height = 1f)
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

/** 저장용 엔티티로 바꾼다. 웹뷰 작업만 지원한다(화면 분할은 다음 PR). */
fun TaskDraft.toEntities(now: Long): Pair<TaskEntity, List<TaskWebViewEntity>> {
    val task = TaskEntity(
        title = title.trim(),
        type = TaskType.WEBVIEW,
        iconKind = IconKind.COLOR,
        iconColor = iconColor,
        createdAt = now,
    )
    val views = webViews
        .filter { it.url.isNotBlank() }
        .mapIndexed { index, draft ->
            val placement = placementFor(draft.display, draft.size)
            TaskWebViewEntity(
                taskId = 0, // 저장할 때 DAO 가 만들어진 작업 id 로 채운다.
                url = requireNotNull(normalizeUrl(draft.url)) { "올바르지 않은 주소: ${draft.url}" },
                display = draft.display,
                x = placement.x,
                y = placement.y,
                width = placement.width,
                height = placement.height,
                position = index,
            )
        }
    return task to views
}
