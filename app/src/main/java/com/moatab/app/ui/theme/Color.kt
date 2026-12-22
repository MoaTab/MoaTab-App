package com.moatab.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 디자인 시스템 tokens.json 의 color 토큰을 그대로 옮긴 값.
// surface = 화면 바탕, surfaceContainerLow = 카드, surfaceContainerLowest = 입력창, surfaceContainer = 아이콘 원 등 연한 면,
// surfaceContainerHigh = 메뉴·대화상자, surfaceVariant = 강한 면(비활성 버튼, 진행 막대), outlineVariant = 카드 선.
// 버튼 선처럼 M3 에 없는 색은 ExtendedColors.kt 의 ExtraColors.
// 앱 화면은 무채색, 강조에만 primary(오렌지). tertiary(틸 그레이)는 화면 분할 유형 전용.

internal val LightColors = lightColorScheme(
    primary = Color(0xFFDB6420),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDB6420),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFFFB68A),
    secondary = Color(0xFF5B616E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E8EC),
    onSecondaryContainer = Color(0xFF16181D),
    tertiary = Color(0xFF2E8B83),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF2E8B83),
    onTertiaryContainer = Color(0xFFFFFFFF),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCEBEB),
    onErrorContainer = Color(0xFFC62828),
    background = Color(0xFFFCFCFD),
    onBackground = Color(0xFF16181D),
    surface = Color(0xFFFCFCFD),
    onSurface = Color(0xFF16181D),
    surfaceVariant = Color(0xFFE6E8EC),
    onSurfaceVariant = Color(0xFF5B616E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF4F5F7),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE6E8EC),
    outline = Color(0xFF8A909C),
    outlineVariant = Color(0xFFE3E5EA),
    inverseSurface = Color(0xFF16181D),
    inverseOnSurface = Color(0xFFFCFCFD),
    scrim = Color(0xFF000000),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB68A),
    onPrimary = Color(0xFF522000),
    primaryContainer = Color(0xFFFFB68A),
    onPrimaryContainer = Color(0xFF522000),
    inversePrimary = Color(0xFFDB6420),
    secondary = Color(0xFFA3A9B4),
    onSecondary = Color(0xFF141619),
    secondaryContainer = Color(0xFF1D2024),
    onSecondaryContainer = Color(0xFFECEEF1),
    tertiary = Color(0xFFA8C9C5),
    onTertiary = Color(0xFF1B3533),
    tertiaryContainer = Color(0xFFA8C9C5),
    onTertiaryContainer = Color(0xFF0E2423),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF3A1518),
    onErrorContainer = Color(0xFFFFB4AB),
    background = Color(0xFF0B0C0E),
    onBackground = Color(0xFFECEEF1),
    surface = Color(0xFF0B0C0E),
    onSurface = Color(0xFFECEEF1),
    surfaceVariant = Color(0xFF1D2024),
    onSurfaceVariant = Color(0xFFA3A9B4),
    surfaceContainerLowest = Color(0xFF1D2024),
    surfaceContainerLow = Color(0xFF141619),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF1D2024),
    surfaceContainerHighest = Color(0xFF1D2024),
    outline = Color(0xFF6F7682),
    outlineVariant = Color(0xFF2C3037),
    inverseSurface = Color(0xFFECEEF1),
    inverseOnSurface = Color(0xFF16181D),
    scrim = Color(0xFF000000),
)
