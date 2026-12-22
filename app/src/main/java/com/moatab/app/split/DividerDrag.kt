package com.moatab.app.split

import com.moatab.app.ui.taskcreate.MAX_SPLIT_RATIO
import com.moatab.app.ui.taskcreate.MIN_SPLIT_RATIO
import kotlin.math.abs

/** 분할선을 끄는 시작점과 끝점(px, 화면 전체 기준). */
internal data class DividerDrag(val startX: Float, val startY: Float, val endX: Float, val endY: Float)

/**
 * 반반인 분할선을 [ratio] 자리로 끄는 동작. 세로 화면은 위아래, 가로 화면은 좌우로 나뉜다.
 * 예전에 저장한 범위 밖의 비율은 가장 가까운 값으로 맞춘다.
 */
internal fun dividerDrag(screenWidth: Int, screenHeight: Int, ratio: Float): DividerDrag {
    val target = ratio.coerceIn(MIN_SPLIT_RATIO, MAX_SPLIT_RATIO)
    val centerX = screenWidth / 2f
    val centerY = screenHeight / 2f
    return if (screenWidth > screenHeight) {
        DividerDrag(centerX, centerY, screenWidth * target, centerY)
    } else {
        DividerDrag(centerX, centerY, centerX, screenHeight * target)
    }
}

/** 분할을 켜면 반반이므로, 거의 반반인 비율은 옮길 필요가 없다. */
internal fun needsDividerDrag(ratio: Float?): Boolean = ratio != null && abs(ratio - 0.5f) >= 0.01f
