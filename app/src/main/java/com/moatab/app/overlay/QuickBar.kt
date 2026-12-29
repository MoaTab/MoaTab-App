package com.moatab.app.overlay

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.Spring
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.tasks.drawableRes
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.Spacing

/** 펼친 바의 크기(dp, sp). 설정의 배율은 그림을 줄이되 누르는 칸, 바 폭, 글자는 하한 밑으로 줄이지 않는다. */
internal data class BarSizes(val icon: Float, val cell: Float, val width: Float, val label: Float)

internal fun barSizes(scale: Float): BarSizes = BarSizes(
    icon = 44f * scale,
    cell = maxOf(48f, 48f * scale),
    width = maxOf(52f, 64f * scale),
    label = maxOf(11f, 11f * scale),
)

/**
 * 오버레이 퀵 작업 바(Navigation Rail). 화면 가장자리에 붙는 어두운 판.
 * 퀵 작업 원형 아이콘과 라벨을 세로로 나열하고, 실행 중인 작업은 주황 링.
 * 접으면 가장자리에 반원 손잡이만 남고, 손잡이를 끌어 떼는 만큼([lift]) 동그래진다.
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
    lift: Float = 0f,
    scale: Float = 1f,
    /** 작업이 넘쳐 안에서 위아래로 넘길 수 있게 됐는지 알린다. */
    onScrollableChange: (Boolean) -> Unit = {},
) {
    if (collapsed) {
        LaunchedEffect(Unit) { onScrollableChange(false) }
        CollapsedHandle(
            side = side,
            pull = lift,
            onClick = onToggleCollapsed,
            modifier = modifier,
        )
    } else {
        ExpandedBar(tasks, runningTaskIds, side, barSizes(scale), onToggleCollapsed, onTaskClick, onScrollableChange, modifier)
    }
}

@Composable
private fun ExpandedBar(
    tasks: List<TaskWithWebViews>,
    runningTaskIds: Set<Long>,
    side: QuickBarSide,
    sizes: BarSizes,
    onCollapse: () -> Unit,
    onTaskClick: (TaskWithWebViews) -> Unit,
    onScrollableChange: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val scroll = rememberScrollState()
    val scrollable = scroll.maxValue > 0
    LaunchedEffect(scrollable) { onScrollableChange(scrollable) }
    // 화면의 절반을 넘으면 그 안에서 넘긴다.
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp
    // 시안: 가장자리에서 8dp 떨어져 뜨는 판. 기본 폭 64dp, 작게 해도 52dp.
    Surface(
        shape = RoundedCornerShape(Radii.overlay),
        color = OverlayColors.glass,
        border = BorderStroke(1.dp, OverlayColors.glassBorder),
        modifier = modifier
            .padding(if (side == QuickBarSide.RIGHT) PaddingValues(end = 8.dp) else PaddingValues(start = 8.dp))
            .width(sizes.width.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp - RailRing),
            modifier = Modifier.padding(top = 12.dp - RailRing, bottom = 4.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = maxListHeight)
                    .verticalScroll(scroll)
                    // 넘기는 목록은 경계 밖을 자르므로, 실행 중 링이 나갈 자리를 안에 둔다.
                    .padding(vertical = RailRing),
            ) {
                tasks.forEach { item ->
                    QuickBarItem(
                        item = item,
                        sizes = sizes,
                        running = item.task.id in runningTaskIds,
                        onClick = { onTaskClick(item) },
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 48.dp, height = 48.dp)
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

/** 실행 중 링의 두께. 아이콘 원 바깥으로 이만큼 나간다. */
private val RailRing = 2.dp

@Composable
private fun QuickBarItem(item: TaskWithWebViews, sizes: BarSizes, running: Boolean, onClick: () -> Unit) {
    val tint = if (running) OverlayColors.railActive else OverlayColors.onGlass
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(sizes.cell.dp)
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizes.icon.dp)
                .drawBehind {
                    // 실행 중 링: 아이콘 원 바깥으로 2dp.
                    if (running) {
                        val w = RailRing.toPx()
                        drawCircle(OverlayColors.railActive, radius = size.minDimension / 2 + w / 2, style = Stroke(w))
                    }
                }
                .background(
                    if (running) OverlayColors.railActive.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f),
                    CircleShape,
                ),
        ) {
            RailGlyph(item.task, tint, sizes.icon)
        }
        Text(
            text = item.task.title.trim(),
            style = RailLabelStyle.copy(fontSize = sizes.label.sp, lineHeight = (sizes.label + 3f).sp),
            color = if (running) OverlayColors.railActive else OverlayColors.onGlassVariant,
            maxLines = 2,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}

private val RailLabelStyle = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)

/** 레일 아이콘: 시안처럼 어두운 유리 위의 한 색 선 그림. 올린 이미지는 그대로, 그림이 없으면 첫 글자. */
@Composable
private fun RailGlyph(task: TaskEntity, tint: Color, size: Float) {
    val glyph = if (task.iconKind == IconKind.GLYPH) TaskGlyph.fromKey(task.iconGlyph) else null
    when {
        task.iconKind == IconKind.IMAGE && task.iconImageFile != null ->
            TaskIcon(task, size = size.dp)
        glyph != null -> Icon(
            painter = painterResource(glyph.drawableRes()),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size / 2f).dp),
        )
        else -> Text(
            text = task.title.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
            style = TextStyle(fontSize = (17f * size / 44f).sp, fontWeight = FontWeight.SemiBold),
            color = tint,
        )
    }
}

/**
 * 접힌 상태: 엣지 드로어 손잡이와 같은 28x84dp 반원. 화살표가 주황이라 드로어 손잡이와 구분된다.
 * 가장자리에서 끌어낸 만큼([pull], 0..1) 반원에서 56dp 원으로 바뀐다. 손가락에 붙어 오도록 끄는 값을 늦춤 없이 그대로 그린다.
 */
@Composable
private fun CollapsedHandle(side: QuickBarSide, pull: Float, onClick: () -> Unit, modifier: Modifier) {
    val right = side == QuickBarSide.RIGHT
    val lift = pull
    val attached = pull == 0f
    val shape = LiftedTabShape(lift, onRight = right)
    // 모양이 바뀌는 동안 창 크기까지 매번 바뀌면 떨리므로, 그동안은 창을 가장 큰 크기로 둔다.
    Box(
        contentAlignment = if (right) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = modifier.size(if (attached) HandleClosedWidth else HandleLiftedSize, HandleHeight),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(lerp(HandleClosedWidth, HandleLiftedSize, lift), lerp(HandleHeight, HandleLiftedSize, lift))
                .clip(shape)
                .background(OverlayColors.glass)
                .glassBorder(shape, openLeft = attached && !right, openRight = attached && right)
                .clickable(onClick = onClick),
        ) {
            Icon(
                painterResource(if (right) R.drawable.ic_handle_left else R.drawable.ic_handle_right),
                contentDescription = stringResource(R.string.overlay_quickbar_expand),
                tint = OverlayColors.railActive,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
