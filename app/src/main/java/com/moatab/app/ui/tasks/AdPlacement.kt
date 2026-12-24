package com.moatab.app.ui.tasks

/** 광고와 광고 사이에 적어도 보여야 하는 칸 수. */
internal const val AD_SPACING = 4

/**
 * 광고를 넣을 자리. 값 i 는 i 번째 그룹 바로 아래다. 그룹 중간에는 넣지 않는다.
 * [rows] 는 그룹마다 화면에서 차지하는 칸 수: 펼친 그룹은 작업 수, 접었거나 빈 그룹은 머리줄 한 칸.
 * [AD_SPACING] 칸이 쌓인 뒤의 그룹 경계에 넣고, 그만큼 쌓인 경계가 없으면 맨 아래에 하나만 둔다.
 */
internal fun adPositions(rows: List<Int>): Set<Int> {
    val positions = mutableSetOf<Int>()
    var since = 0
    // 마지막 그룹 아래는 그룹 사이가 아니다.
    for (index in 0 until rows.lastIndex) {
        since += rows[index]
        if (since >= AD_SPACING) {
            positions += index
            since = 0
        }
    }
    if (positions.isEmpty() && rows.isNotEmpty()) positions += rows.lastIndex
    return positions
}
