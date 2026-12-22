package com.moatab.app.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.ui.tasks.drawableRes
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing

/** 레일 아이콘 아래에 쓰는 짧은 라벨(최대 4자). */
internal const val RAIL_LABEL_MAX = 4

internal fun railLabel(title: String): String = title.trim().take(RAIL_LABEL_MAX).trimEnd()

/**
 * 오버레이 퀵 작업 바(Navigation Rail). 화면 가장자리에 붙는 어두운 유리 알약.
 * 퀵 작업 원형 아이콘과 라벨을 세로로 나열하고, 실행 중인 작업은 주황 링.
 * 접으면 가장자리에 얇은 세로 막대만 남고, 실행 중이면 막대가 주황색이다.
 * [side] 로 왼쪽/오른쪽 가장자리 모양을 고른다.
 */
@Composable
internal fun QuickBar(
    tasks: List<TaskWithWebViews>,
    runningTaskIds: Set<Long>,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onTaskClick: (TaskWithWebViews) -> Unit,
    modifier: Modifier = Modifier,
    side: QuickBarSide = QuickBarSide.RIGHT,
) {
    if (collapsed) {
        CollapsedHandle(
            running = runningTaskIds.isNotEmpty(),
            side = side,
            onClick = onToggleCollapsed,
            modifier = modifier,
        )
    } else {
        ExpandedBar(tasks, runningTaskIds, side, onToggleCollapsed, onTaskClick, modifier)
    }
}

@Composable
private fun ExpandedBar(
    tasks: List<TaskWithWebViews>,
    runningTaskIds: Set<Long>,
    side: QuickBarSide,
    onCollapse: () -> Unit,
    onTaskClick: (TaskWithWebViews) -> Unit,
    modifier: Modifier,
) {
    // 시안: 가장자리에서 8dp 떨어져 뜨는 64dp 유리 알약.
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = OverlayColors.glass,
        border = BorderStroke(1.dp, OverlayColors.glassBorder),
        modifier = modifier
            .padding(if (side == QuickBarSide.RIGHT) PaddingValues(end = 8.dp) else PaddingValues(start = 8.dp))
            .width(Sizes.railWidth),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        ) {
            tasks.forEach { item ->
                QuickBarItem(
                    item = item,
                    running = item.task.id in runningTaskIds,
                    onClick = { onTaskClick(item) },
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 48.dp, height = 32.dp)
                    .clickable(onClick = onCollapse),
            ) {
                Icon(
                    painterResource(
                        if (side == QuickBarSide.RIGHT) R.drawable.ic_chevron_right else R.drawable.ic_chevron_left,
                    ),
                    contentDescription = stringResource(R.string.overlay_quickbar_collapse),
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickBarItem(item: TaskWithWebViews, running: Boolean, onClick: () -> Unit) {
    val tint = if (running) OverlayColors.railActive else OverlayColors.onGlass
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .drawBehind {
                    // 실행 중 링: 44dp 원 바깥으로 2dp.
                    if (running) {
                        val w = 2.dp.toPx()
                        drawCircle(OverlayColors.railActive, radius = size.minDimension / 2 + w / 2, style = Stroke(w))
                    }
                }
                .background(
                    if (running) OverlayColors.railActive.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f),
                    CircleShape,
                ),
        ) {
            RailGlyph(item.task, tint)
        }
        Text(
            text = railLabel(item.task.title),
            style = RailLabelStyle,
            color = if (running) OverlayColors.railActive else OverlayColors.onGlassVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}

private val RailLabelStyle = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)

/** 레일 아이콘: 시안처럼 어두운 유리 위의 한 색 선 그림. 올린 이미지는 그대로, 그림이 없으면 첫 글자. */
@Composable
private fun RailGlyph(task: TaskEntity, tint: Color) {
    val glyph = if (task.iconKind == IconKind.GLYPH) TaskGlyph.fromKey(task.iconGlyph) else null
    when {
        task.iconKind == IconKind.IMAGE && task.iconImageFile != null ->
            TaskIcon(task, size = 44.dp)
        glyph != null -> Icon(
            painter = painterResource(glyph.drawableRes()),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        else -> Text(
            text = task.title.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
            color = tint,
        )
    }
}

/** 접힌 상태: 가장자리의 14x72dp 유리 손잡이와 안쪽 4x36dp 막대(실행 중이면 주황). */
@Composable
private fun CollapsedHandle(running: Boolean, side: QuickBarSide, onClick: () -> Unit, modifier: Modifier) {
    val right = side == QuickBarSide.RIGHT
    val shape = EdgeTabShape(8.dp, onRight = right)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(14.dp)
            .height(72.dp)
            .clip(shape)
            .background(OverlayColors.glass)
            .glassBorder(shape, openLeft = !right, openRight = right)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(36.dp)
                .background(
                    color = if (running) OverlayColors.railActive else OverlayColors.handle,
                    shape = RoundedCornerShape(2.dp),
                ),
        )
    }
}
