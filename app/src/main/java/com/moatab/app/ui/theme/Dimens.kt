package com.moatab.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** tokens.json 의 spacing / size 토큰. */
object Spacing {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s6 = 24.dp
    val s8 = 32.dp
}

object Sizes {
    val touchTarget = 48.dp
    val railWidth = 64.dp
    val railItem = 44.dp
    val quickSlot = 72.dp
    val edgeHandleWidth = 8.dp
    val floatingMinWidth = 200.dp
    val bottomCtaHeight = 56.dp
    val overlayBlur = 24.dp
}

// radius-sm 8 / md 12 / lg 16 / xl 28
internal val MoaTabShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
