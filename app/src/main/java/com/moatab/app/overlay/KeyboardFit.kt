package com.moatab.app.overlay

/** 키보드 위 빈 자리 중 웹 창에 남겨 주는 최소 비율. */
private const val KEYBOARD_MIN_SHARE = 0.6f

/**
 * 키보드에 가리는 창의 새 (위쪽, 높이). 아래 끝을 키보드에 맞추고, 위쪽은 되도록 두어 뒤 앱이 계속 보이게 한다.
 * 남는 높이가 너무 작으면 빈 자리([areaTop]~[keyboardTop])의 [KEYBOARD_MIN_SHARE] 까지만 위로 늘린다.
 */
internal fun keyboardFit(top: Int, height: Int, keyboardTop: Int, areaTop: Int): Pair<Int, Int> {
    val space = (keyboardTop - areaTop).coerceAtLeast(1)
    val fitted = maxOf(keyboardTop - top, (space * KEYBOARD_MIN_SHARE).toInt()).coerceAtMost(minOf(height, space))
    return keyboardTop - fitted to fitted
}
