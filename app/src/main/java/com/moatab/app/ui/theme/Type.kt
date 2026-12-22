package com.moatab.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// TODO: Pretendard 번들 여부가 정해지면 교체. 지금은 시스템 기본(한글은 Noto Sans CJK).
private val Sans = FontFamily.Default

/**
 * 디자인(CSS)의 줄 높이 방식: 한 줄이어도 lineHeight 만큼 높이를 차지하고 글자는 그 가운데에 놓인다.
 * Compose 기본값은 첫 줄 위와 마지막 줄 아래를 잘라내 글자 상자가 디자인보다 낮아진다.
 */
internal val CssLineHeight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/**
 * 디자인의 `word-break: keep-all`: 한글 낱말 중간에서 줄을 바꾸지 않는다.
 * 이어진 한글 사이에 보이지 않는 낱말 이음표(U+2060)를 넣는다.
 */
internal fun keepAll(text: String): String = text.replace(HangulPair, "$1\u2060")

private val HangulPair = Regex("([가-힣])(?=[가-힣.,])")

/** 22sp 이상 큰 글자의 자간. */
internal val TightSpacing = (-0.02).em

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(
        fontFamily = Sans,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        lineHeightStyle = CssLineHeight,
        letterSpacing = if (size >= 22) TightSpacing else TextUnit.Unspecified,
    )

internal val MoaTabTypography = Typography(
    displaySmall = style(36, 44, FontWeight.SemiBold),
    headlineMedium = style(28, 36, FontWeight.SemiBold),
    headlineSmall = style(24, 32, FontWeight.SemiBold),
    titleLarge = style(22, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.SemiBold),
    labelSmall = style(11, 16, FontWeight.SemiBold),
)
