package com.moatab.app.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moatab.app.R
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
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = OverlayColors.glassStrong,
        border = BorderStroke(1.dp, OverlayColors.glassBorder),
        modifier = modifier.width(Sizes.railWidth),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            modifier = Modifier.padding(vertical = Spacing.s2),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(Sizes.touchTarget)
                    .clickable(onClick = onCollapse),
            ) {
                Icon(
                    if (side == QuickBarSide.RIGHT) {
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight
                    } else {
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                    },
                    contentDescription = stringResource(R.string.overlay_quickbar_collapse),
                    tint = OverlayColors.onGlassVariant,
                )
            }
            tasks.forEach { item ->
                QuickBarItem(
                    item = item,
                    running = item.task.id in runningTaskIds,
                    onClick = { onTaskClick(item) },
                )
            }
        }
    }
}

@Composable
private fun QuickBarItem(item: TaskWithWebViews, running: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(Sizes.railWidth)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s1),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(Sizes.touchTarget)
                .border(
                    width = if (running) 2.dp else 0.dp,
                    color = if (running) OverlayColors.railActive else Color.Transparent,
                    shape = CircleShape,
                ),
        ) {
            TaskIcon(item.task)
        }
        Text(
            text = railLabel(item.task.title),
            style = MaterialTheme.typography.labelSmall,
            color = if (running) OverlayColors.railActive else OverlayColors.onGlass,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}

/** 접힌 상태: 가장자리의 얇은 세로 막대(터치 영역은 24dp). 드로어의 화살표 손잡이와 모양이 다르다. */
@Composable
private fun CollapsedHandle(running: Boolean, side: QuickBarSide, onClick: () -> Unit, modifier: Modifier) {
    val right = side == QuickBarSide.RIGHT
    Box(
        contentAlignment = if (right) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = modifier
            .width(24.dp)
            .height(96.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .width(Sizes.edgeHandleWidth)
                .fillMaxHeight()
                .background(
                    color = if (running) OverlayColors.railActive else OverlayColors.handle,
                    shape = if (right) {
                        RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                    } else {
                        RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                    },
                ),
        )
    }
}
