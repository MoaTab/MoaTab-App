package com.moatab.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.sqrt

/** 원 모양 그림자 한 겹(CSS box-shadow). 단위는 dp, [inset] 은 안쪽 그림자. */
private class CircleShadow(val y: Float, val blur: Float, val color: Color, val inset: Boolean = false)

/** 전원 버튼의 색과 그림자. 그라데이션은 모두 위에서 아래로. */
private class PowerColors(
    val rim: List<Color>,
    val rimShadow: Color,
    val rimLine: Color,
    val rimLight: Color,
    val face: List<Color>,
    val inner: List<Color>,
    val line: Color,
    val shadows: List<CircleShadow>,
)

private val Ink = Color(0xFF16181D)
private val Brown = Color(0xFF522000)

private fun powerColors(on: Boolean, dark: Boolean): PowerColors {
    val shade = if (dark) Color.Black else Ink
    return PowerColors(
        rim = if (dark) listOf(Color(0xFF050607), Color(0xFF22262B)) else listOf(Color(0xFFD3D8DF), Color(0xFFF6F7F9)),
        rimShadow = shade.copy(alpha = if (dark) 0.64f else 0.20f),
        rimLine = shade.copy(alpha = if (dark) 0.22f else 0.07f),
        rimLight = Color.White.copy(alpha = if (dark) 0.10f else 1f),
        face = when {
            on && dark -> listOf(Color(0xFFF2A277), Color(0xFFFFC3A0))
            on -> listOf(Color(0xFFC4541A), Color(0xFFE9763A))
            dark -> listOf(Color(0xFF34383F), Color(0xFF1B1E22))
            else -> listOf(Color.White, Color(0xFFE4E7EC))
        },
        inner = when {
            on && dark -> listOf(Color(0xFFFFBE99), Color(0xFFFFAE7F))
            on -> listOf(Color(0xFFE06C2B), Color(0xFFD45C18))
            dark -> listOf(Color(0xFF212429), Color(0xFF2B2F35))
            else -> listOf(Color(0xFFF0F2F5), Color(0xFFFDFDFE))
        },
        line = if (on) Brown.copy(alpha = 0.55f) else shade.copy(alpha = if (dark) 0.39f else 0.12f),
        shadows = if (on) {
            // 눌린 모양: 안쪽 위가 어둡다.
            listOf(
                CircleShadow(1f, 3f, shade.copy(alpha = if (dark) 0.51f else 0.16f)),
                CircleShadow(-1.5f, 0f, Color.White.copy(alpha = 0.28f), inset = true),
                CircleShadow(5f, 10f, Brown.copy(alpha = 0.30f), inset = true),
            )
        } else {
            // 튀어나온 모양: 아래로 그림자가 진다.
            listOf(
                CircleShadow(12f, 16f, shade.copy(alpha = if (dark) 0.54f else 0.17f)),
                CircleShadow(3f, 4f, shade.copy(alpha = if (dark) 0.45f else 0.14f)),
                CircleShadow(-3f, 4f, shade.copy(alpha = if (dark) 0.26f else 0.08f), inset = true),
                CircleShadow(1.5f, 0f, if (dark) Color.White.copy(alpha = 0.10f) else Color.White, inset = true),
            )
        },
    )
}

/**
 * 입체 전원 버튼. 움푹한 테두리([rim]) 안에 버튼([button])이 있고 안쪽 면이 한 겹 더 있다.
 * 크기는 테두리까지 포함한다. [shadowScale] 은 작은 버튼에서 그림자를 줄이는 비율.
 */
@Composable
internal fun PowerButton(
    on: Boolean,
    label: String,
    onClick: () -> Unit,
    rim: Dp,
    button: Dp,
    innerInset: Dp,
    shadowScale: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 그림만 필요할 때 false. 누르기를 붙이지 않아 아래의 손짓을 가로막지 않는다. */
    interactive: Boolean = true,
    content: @Composable BoxScope.(contentColor: Color) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val colors = remember(on, dark) { powerColors(on, dark) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(rim)
            .drawBehind {
                val unit = shadowScale.dp.toPx()
                val rimR = size.minDimension / 2
                val faceR = button.toPx() / 2
                val innerR = faceR - innerInset.toPx()
                // 테두리 홈: 아래 끝에 밝은 1dp 선, 안쪽 위에 그림자.
                drawCircle(colors.rimLight, rimR, center + Offset(0f, 1.dp.toPx()))
                drawCircle(vertical(colors.rim, rimR), rimR)
                shadow(CircleShadow(3f, 7f, colors.rimShadow, inset = true), rimR, unit)
                drawCircle(colors.rimLine, rimR - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
                // 버튼
                colors.shadows.filter { !it.inset }.forEach { shadow(it, faceR, unit) }
                drawCircle(colors.line, faceR + 1.dp.toPx())
                drawCircle(vertical(colors.face, faceR), faceR)
                colors.shadows.filter { it.inset }.forEach { shadow(it, faceR, unit) }
                drawCircle(vertical(colors.inner, innerR), innerR)
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(button)
                .clip(CircleShape)
                .then(
                    if (!interactive) {
                        Modifier
                    } else {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(),
                                enabled = enabled,
                                role = Role.Button,
                                onClick = onClick,
                            )
                            .semantics(mergeDescendants = true) { contentDescription = label }
                    },
                ),
        ) {
            content(if (on) scheme.onPrimary else scheme.onSurfaceVariant)
        }
    }
}

private fun DrawScope.vertical(colors: List<Color>, radius: Float) =
    Brush.verticalGradient(colors, startY = center.y - radius, endY = center.y + radius)

/** 흐린 원 그림자를 방사형 그라데이션으로 그린다(흐림 필터는 API 28 부터라 쓰지 않는다). */
private fun DrawScope.shadow(shadow: CircleShadow, radius: Float, unit: Float) {
    val at = center + Offset(0f, shadow.y * unit)
    val sigma = (shadow.blur * unit / 2).coerceAtLeast(0.35f)
    val end = radius + 3 * sigma
    val start = (radius - 3 * sigma).coerceAtLeast(0f)
    val stops = Array(STOPS) { i ->
        val d = start + (end - start) * i / (STOPS - 1)
        val inside = 1f - gaussianCdf((d - radius) / sigma)
        d / end to shadow.color.copy(alpha = shadow.color.alpha * if (shadow.inset) 1f - inside else inside)
    }
    val brush = Brush.radialGradient(*stops, center = at, radius = end)
    if (shadow.inset) drawCircle(brush, radius) else drawCircle(brush, end, at)
}

private const val STOPS = 17

/** 표준 정규분포의 누적값(로지스틱 근사보다 정확한 Zelen–Severo 식). */
private fun gaussianCdf(x: Float): Float {
    if (x < 0) return 1f - gaussianCdf(-x)
    val t = 1f / (1f + 0.33267f * x)
    val density = exp(-x * x / 2) / sqrt(2 * Math.PI).toFloat()
    return 1f - density * (0.4361836f * t - 0.1201676f * t * t + 0.937298f * t * t * t)
}
