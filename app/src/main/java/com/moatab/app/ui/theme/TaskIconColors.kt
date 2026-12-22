package com.moatab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** 작업 색([background])과 그 위에 놓는 ✓ 색([content]). */
data class TaskIconColor(val background: Color, val content: Color)

/**
 * 작업 아이콘 색 7가지(디자인 "아이콘 색" 순서: 주황, 파랑, 보라, 분홍, 초록, 청록, 회색).
 * 타일에서는 아이콘 그림에만 쓴다. 다크 테마에서는 주황·청록이 밝아지고 나머지는 거의 그대로다(디자인 "이름·아이콘 다크").
 */
object TaskIconColors {
    const val COUNT = 7

    /** 화면 분할 작업의 기본 색(청록). */
    const val SPLIT_DEFAULT = 5

    private val light = listOf(
        Color(0xFFDB6420), Color(0xFF5B8FD6), Color(0xFF7A5BC2), Color(0xFFD96C8C),
        Color(0xFF4E9152), Color(0xFF2E8B83), Color(0xFF8E8E93),
    ).map { TaskIconColor(it, Color.White) }

    private val dark = listOf(
        TaskIconColor(Color(0xFFFFB68A), Color(0xFF522000)),
        TaskIconColor(Color(0xFF5B8FD6), Color.White),
        TaskIconColor(Color(0xFF7A5BC2), Color.White),
        TaskIconColor(Color(0xFFD96C8C), Color.White),
        TaskIconColor(Color(0xFF4E9152), Color.White),
        TaskIconColor(Color(0xFFA8C9C5), Color(0xFF0E2423)),
        TaskIconColor(Color(0xFF6F7682), Color.White),
    )

    /** 기기 설정이 아니라 지금 적용된 앱 테마를 따른다(설정에서 라이트·다크를 고를 수 있다). */
    @Composable
    fun get(
        index: Int,
        darkTheme: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    ): TaskIconColor {
        val palette = if (darkTheme) dark else light
        return palette[index.mod(COUNT)]
    }
}
