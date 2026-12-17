package com.moatab.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 작업 아이콘 배경·글자 색 한 쌍. */
data class TaskIconColor(val background: Color, val content: Color)

/**
 * 작업 아이콘 색 7가지. 라이트 테마는 진한 배경 + 흰 글자,
 * 다크 테마는 밝은 배경 + 어두운 글자(디자인 시스템 규칙).
 */
object TaskIconColors {
    const val COUNT = 7

    private val light = listOf(
        Color(0xFFDB6420), Color(0xFF2E8B83), Color(0xFF3F6FD1), Color(0xFF7B5CC9),
        Color(0xFFC2487A), Color(0xFF4C8B3F), Color(0xFF5E5E62),
    ).map { TaskIconColor(it, Color.White) }

    private val dark = listOf(
        TaskIconColor(Color(0xFFFFB68A), Color(0xFF522000)),
        TaskIconColor(Color(0xFFA8C9C5), Color(0xFF0E2423)),
        TaskIconColor(Color(0xFFAFC6FF), Color(0xFF0F2C6E)),
        TaskIconColor(Color(0xFFCFBDFE), Color(0xFF2F1C6B)),
        TaskIconColor(Color(0xFFFFB1CE), Color(0xFF5B1136)),
        TaskIconColor(Color(0xFFA8D99B), Color(0xFF12380B)),
        TaskIconColor(Color(0xFFC6C6CA), Color(0xFF2F2F32)),
    )

    @Composable
    fun get(index: Int, darkTheme: Boolean = isSystemInDarkTheme()): TaskIconColor {
        val palette = if (darkTheme) dark else light
        return palette[index.mod(COUNT)]
    }
}
