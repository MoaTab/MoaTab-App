package com.moatab.app.data.settings

/** 퀵 작업 바가 붙는 가장자리. */
enum class QuickBarSide(val key: String) {
    LEFT("left"),
    RIGHT("right"),
    ;

    companion object {
        /** 저장된 값을 읽는다. 없거나 모르는 값이면 오른쪽. */
        fun fromKey(key: String?): QuickBarSide = entries.firstOrNull { it.key == key } ?: RIGHT
    }
}
