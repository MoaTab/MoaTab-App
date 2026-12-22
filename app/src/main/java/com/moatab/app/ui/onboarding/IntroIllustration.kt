package com.moatab.app.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.moatab.app.ui.theme.MoaTabTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.min

/** 온보딩 소개 그림. 디자인의 200x360 폰 일러스트를 그대로 옮긴 것. */
internal enum class IntroArt { OVERLAY, STYLES, SPLIT }

private class ArtColors(
    val surface: Color,
    val grey: Color,
    val card: Color,
    val line: Color,
    val primary: Color,
    val tertiary: Color,
    val divider: Color,
    val onPrimary: Color,
    val onTertiary: Color,
)

@Composable
internal fun IntroIllustration(art: IntroArt, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val colors = ArtColors(
        surface = scheme.surfaceContainerLowest,
        grey = scheme.surfaceVariant,
        card = MoaTabTheme.extraColors.panel,
        line = scheme.outline,
        primary = scheme.primary,
        tertiary = scheme.tertiary,
        divider = if (dark) Color(0xFF1A1A1C) else scheme.onSurface,
        onPrimary = scheme.onPrimary,
        onTertiary = if (dark) Color(0xFF2B5753) else scheme.onTertiary,
    )
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier.fillMaxSize()) {
        val scale = min(size.width / 200f, size.height / 360f)
        val origin = Offset((size.width - 200f * scale) / 2f, (size.height - 360f * scale) / 2f)
        val art2 = Art(this, scale, origin, colors, measurer)
        art2.phone()
        art2.clipScreen {
            when (art) {
                IntroArt.OVERLAY -> art2.overlay()
                IntroArt.STYLES -> art2.styles()
                IntroArt.SPLIT -> art2.split()
            }
        }
    }
}

private class Art(
    val scope: DrawScope,
    val s: Float,
    val o: Offset,
    val c: ArtColors,
    val measurer: TextMeasurer,
) {
    private fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
    private fun sz(w: Float, h: Float) = Size(w * s, h * s)

    fun rect(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color, stroke: Color? = null, sw: Float = 1.6f) {
        scope.drawRoundRect(fill, p(x, y), sz(w, h), CornerRadius(r * s))
        if (stroke != null) {
            scope.drawRoundRect(stroke, p(x, y), sz(w, h), CornerRadius(r * s), style = Stroke(sw * s))
        }
    }

    fun circle(cx: Float, cy: Float, r: Float, fill: Color) {
        scope.drawCircle(fill, r * s, p(cx, cy))
    }

    fun letter(text: String, cx: Float, baseline: Float, color: Color) {
        val fontSize = with(scope) { (26f * s).toSp() }
        val layout = measurer.measure(
            text,
            TextStyle(color = color, fontSize = fontSize, fontWeight = FontWeight.SemiBold),
        )
        scope.drawText(
            layout,
            topLeft = Offset(o.x + cx * s - layout.size.width / 2f, o.y + baseline * s - layout.firstBaseline),
        )
    }

    fun phone() {
        rect(10f, 6f, 180f, 348f, 28f, c.surface, c.line, 2.5f)
    }

    fun clipScreen(block: () -> Unit) {
        val path = Path().apply {
            addRoundRect(RoundRect(p(14f, 10f).x, p(14f, 10f).y, p(186f, 350f).x, p(186f, 350f).y, CornerRadius(24f * s)))
        }
        scope.clipPath(path) { block() }
    }

    private fun backdrop() {
        rect(14f, 10f, 172f, 26f, 0f, c.grey)
        rect(24f, 48f, 74f, 54f, 8f, c.grey)
        rect(104f, 48f, 74f, 54f, 8f, c.grey)
        rect(24f, 110f, 154f, 44f, 8f, c.grey)
        rect(24f, 162f, 154f, 30f, 8f, c.grey)
    }

    fun overlay() {
        backdrop()
        rect(14f, 196f, 172f, 154f, 14f, c.surface, c.line)
        rect(88f, 203f, 24f, 4f, 2f, c.primary)
        rect(26f, 218f, 148f, 116f, 10f, c.primary)
        val play = Path().apply {
            moveTo(p(92f, 254f).x, p(92f, 254f).y)
            lineTo(p(114f, 268f).x, p(114f, 268f).y)
            lineTo(p(92f, 282f).x, p(92f, 282f).y)
            close()
        }
        scope.drawPath(play, c.onPrimary)
        rect(172f, 60f, 9f, 76f, 4.5f, c.primary)
    }

    fun styles() {
        backdrop()
        rect(14f, 116f, 86f, 150f, 0f, c.surface, c.line)
        rect(22f, 130f, 70f, 116f, 8f, c.primary)
        rect(100f, 171f, 12f, 40f, 6f, c.primary)
        val chevron = Path().apply {
            moveTo(p(107f, 184f).x, p(107f, 184f).y)
            lineTo(p(104f, 191f).x, p(104f, 191f).y)
            lineTo(p(107f, 198f).x, p(107f, 198f).y)
        }
        scope.drawPath(
            chevron,
            c.onPrimary,
            style = Stroke(1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        rect(112f, 46f, 68f, 84f, 12f, c.surface, c.line)
        rect(118f, 54f, 56f, 5f, 2.5f, c.grey)
        rect(118f, 66f, 56f, 56f, 6f, c.primary)
    }

    fun split() {
        rect(14f, 10f, 172f, 164f, 0f, c.card)
        circle(100f, 82f, 26f, c.primary)
        letter("A", 100f, 91f, c.onPrimary)
        rect(14f, 174f, 172f, 14f, 0f, c.divider)
        rect(78f, 179f, 44f, 4f, 2f, c.primary)
        rect(14f, 188f, 172f, 162f, 0f, c.grey)
        circle(100f, 269f, 26f, c.tertiary)
        letter("B", 100f, 278f, c.onTertiary)
    }
}
