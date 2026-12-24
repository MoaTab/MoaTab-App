package com.moatab.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** M3 ColorScheme 에 없는 MoaTab 전용 색(상태색). */
@Immutable
data class StatusColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

internal val LightStatusColors = StatusColors(
    success = Color(0xFF17693F),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE7F5EC),
    onSuccessContainer = Color(0xFF17693F),
    warningContainer = Color(0xFFFBF1D9),
    onWarningContainer = Color(0xFF7A5200),
)

internal val DarkStatusColors = StatusColors(
    success = Color(0xFF7FD6A2),
    onSuccess = Color(0xFF12301F),
    successContainer = Color(0xFF12301F),
    onSuccessContainer = Color(0xFF7FD6A2),
    warningContainer = Color(0xFF33270B),
    onWarningContainer = Color(0xFFF0C96B),
)

/** M3 ColorScheme 에 맞는 자리가 없는 선과 면. */
@Immutable
data class ExtraColors(
    /** 버튼·입력창처럼 카드 선보다 진한 1dp 선. */
    val outlineStrong: Color,
    /** 화면 바탕 위에 바로 놓이는 넓은 연한 면(앱 고르기 판, 이전 버튼 등). */
    val panel: Color,
    /** 꺼진 스위치의 바탕과 선. */
    val switchOff: Color,
    val switchOffBorder: Color,
    /** 두 칸 고르기에서 고른 칸. */
    val segmentSelected: Color,
    /** 탭 옆 작업 수, 하단 메뉴의 선택 안 된 항목. */
    val tabCount: Color,
    /** 작업 만들기 단계 표시의 남은 칸. */
    val stepTrack: Color,
)

internal val LightExtraColors = ExtraColors(
    outlineStrong = Color(0xFFD0D4DB),
    panel = Color(0xFFF4F5F7),
    switchOff = Color(0xFFE6E8EC),
    switchOffBorder = Color(0xFFD0D4DB),
    segmentSelected = Color(0xFFFCFCFD),
    tabCount = Color(0xFF6B717D),
    stepTrack = Color(0xFFE6E8EC),
)

internal val DarkExtraColors = ExtraColors(
    outlineStrong = Color(0xFF2C3037),
    panel = Color(0xFF141619),
    switchOff = Color(0xFF141619),
    switchOffBorder = Color(0xFF4A505B),
    segmentSelected = Color(0xFF3A3F48),
    tabCount = Color(0xFF8A909C),
    stepTrack = Color(0xFF2C3037),
)

/**
 * 오버레이(타사 앱 위에 뜨는 어두운 면) 색. 테마와 무관하게 고정.
 * 유일한 유채색은 [railActive].
 */
object OverlayColors {
    /** 흐림·그림자 없이 거의 불투명한 면(94%)과 흰색 16% 선. */
    val glass = Color(0xF0141619)
    val glassBorder = Color(0x29FFFFFF)
    val onGlass = Color(0xFFF2F2F4)
    val onGlassVariant = Color(0xFFC4C4C8)
    val control = Color(0x1FFFFFFF)
    val handle = Color(0x66FFFFFF)
    val railActive = Color(0xFFFFB68A)
    val scrim = Color(0x52000000)
}

internal val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
internal val LocalExtraColors = staticCompositionLocalOf { LightExtraColors }
