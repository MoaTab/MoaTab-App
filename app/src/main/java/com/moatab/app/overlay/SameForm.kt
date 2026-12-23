package com.moatab.app.overlay

import com.moatab.app.data.local.OverlayDisplay

/**
 * 같은 형태(드로어·팝업·바텀시트)의 창은 함께 띄우지 않는다. 새 작업이 [opening] 형태를 열 때
 * 떠 있는 창([open]: 작업 id → 웹뷰 id → 형태) 중 닫아야 할 (작업 id, 웹뷰 id).
 */
internal fun windowsReplacedBy(
    open: Map<Long, Map<Long, OverlayDisplay>>,
    opening: Set<OverlayDisplay>,
): List<Pair<Long, Long>> = open.flatMap { (taskId, windows) ->
    windows.filterValues { it in opening }.keys.map { taskId to it }
}
