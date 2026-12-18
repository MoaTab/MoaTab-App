package com.moatab.app.data.local

/** 작업 아이콘으로 고를 수 있는 그림 13가지(디자인 "대표 아이콘" 순서). [key] 를 DB 에 저장한다. */
enum class TaskGlyph(val key: String) {
    STAR("star"),
    HEART("heart"),
    BOLT("bolt"),
    BOOKMARK("bookmark"),
    CART("cart"),
    MUSIC("music"),
    GAMEPAD("gamepad"),
    GLOBE("globe"),
    PLAY("play"),
    LIST("list"),
    CHAT("chat"),
    GIFT("gift"),
    COIN("coin"),

    /** 화면 분할 작업의 기본 그림. 고르는 목록에는 없다. */
    COLUMNS("columns"),
    ;

    companion object {
        fun fromKey(key: String?): TaskGlyph? = entries.firstOrNull { it.key == key }

        /** 아이콘 고르기에 보이는 13가지. */
        val pickable: List<TaskGlyph> = entries.filter { it != COLUMNS }
    }
}
