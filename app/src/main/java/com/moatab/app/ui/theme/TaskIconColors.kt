package com.moatab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** 작업 아이콘 배경·글자 색 한 쌍. */
data class TaskIconColor(val background: Color, val content: Color)

/**
 * 작업 아이콘 색 7가지(디자인 "아이콘 색" 순서: 주황, 파랑, 보라, 분홍, 초록, 청록, 회색).
 * 라이트 테마는 진한 배경 + 흰 글자, 다크 테마는 밝은 배경 + 어두운 글자(디자인 시스템 규칙).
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
        TaskIconColor(Color(0xFFAFC6FF), Color(0xFF0F2C6E)),
        TaskIconColor(Color(0xFFCFBDFE), Color(0xFF2F1C6B)),
        TaskIconColor(Color(0xFFFFB1CE), Color(0xFF5B1136)),
        TaskIconColor(Color(0xFFA8D99B), Color(0xFF12380B)),
        TaskIconColor(Color(0xFFA8C9C5), Color(0xFF0E2423)),
        TaskIconColor(Color(0xFFC6C6CA), Color(0xFF2F2F32)),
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
