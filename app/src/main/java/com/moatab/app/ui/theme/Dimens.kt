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
    /** 떠 있는 창의 최소 높이. 만들기 3단계의 배치에서도 같다. */
    val floatingMinHeight = 120.dp
    val bottomCtaHeight = 56.dp
    val overlayBlur = 24.dp
}

/** 디자인의 모서리: 카드·버튼·입력창 8, 작은 버튼·상태 칩 6, 시트·대화상자 12, 퀵 바와 오버레이 메뉴 16. */
object Radii {
    val card = 8.dp
    val chip = 6.dp
    val sheet = 12.dp
    val overlay = 16.dp
}

internal val MoaTabShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
)
