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
    success = Color(0xFF2E6B30),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFB6F2AF),
    onSuccessContainer = Color(0xFF002106),
    warningContainer = Color(0xFFFFDF9E),
    onWarningContainer = Color(0xFF261A00),
)

internal val DarkStatusColors = StatusColors(
    success = Color(0xFF95D594),
    onSuccess = Color(0xFF00390F),
    successContainer = Color(0xFF155221),
    onSuccessContainer = Color(0xFFB6F2AF),
    warningContainer = Color(0xFF5C4200),
    onWarningContainer = Color(0xFFFFDF9E),
)

/**
 * 오버레이(타사 앱 위에 뜨는 유리 면) 색. 테마와 무관하게 고정.
 * 유일한 유채색은 [railActive].
 */
object OverlayColors {
    val glass = Color(0xD92C2C2E)
    val glassStrong = Color(0xEB1E1E20)
    val glassBorder = Color(0x1FFFFFFF)
    val onGlass = Color(0xFFF2F2F4)
    val onGlassVariant = Color(0xFFC4C4C8)
    val control = Color(0x1FFFFFFF)
    val handle = Color(0x66FFFFFF)
    val railActive = Color(0xFFFFB68A)
    val scrim = Color(0x52000000)
}

internal val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
