package com.moatab.app.ui.home

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.common.MenuRow
import com.moatab.app.ui.common.AppDropdownMenu
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import androidx.compose.foundation.BorderStroke
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.keepAll
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.tasks.describe
import com.moatab.app.ui.theme.Spacing

private sealed interface QuickEntry {
    data class Item(val task: TaskWithWebViews) : QuickEntry
    data object Add : QuickEntry
}

private val QuickLabelStyle = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)

/**
 * 홈 퀵 작업 띠: 화면 가로 전체 폭, 높이 128dp, 바탕 없음. 칸 하나가 130dp 이고 옆으로 넘기면 칸에 붙는다.
 * 칸을 누르면 실행·빼기 메뉴가 뜨고, 빈 칸 '추가'를 누르면 고르는 목록이 뜬다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun QuickStrip(
    tasks: List<TaskWithWebViews>,
    canAdd: Boolean,
    onAddClick: () -> Unit,
    onRun: (TaskWithWebViews) -> Unit,
    onRemove: (TaskWithWebViews) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = tasks.map<TaskWithWebViews, QuickEntry> { QuickEntry.Item(it) } +
        if (canAdd) listOf(QuickEntry.Add) else emptyList()
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        flingBehavior = rememberSnapFlingBehavior(listState),
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
            .padding(top = 14.dp),
    ) {
        items(entries) { entry ->
            Box(modifier = Modifier.width(130.dp), contentAlignment = Alignment.TopCenter) {
                when (entry) {
                    is QuickEntry.Item -> QuickTaskCell(
                        entry.task,
                        onRun = { onRun(entry.task) },
                        onRemove = { onRemove(entry.task) },
                    )
                    QuickEntry.Add -> AddQuickCell(onClick = onAddClick)
                }
            }
        }
    }
}

/** 퀵 작업 칸: 64dp 아이콘 아래에 제목(최대 2줄, 폭 100dp). 누르면 메뉴가 뜬다. */
@Composable
private fun QuickTaskCell(item: TaskWithWebViews, onRun: () -> Unit, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(Radii.card))
            .clickable(role = Role.Button) { menuOpen = true }
            .padding(horizontal = 8.dp),
    ) {
        TaskIcon(
            item.task,
            size = 64.dp,
            background = colors.surfaceContainerLow,
            line = MoaTabTheme.extraColors.outlineStrong,
            tint = colors.onSurface,
        )
        Text(
            text = keepAll(item.task.title),
            style = QuickLabelStyle,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(100.dp),
        )
        AppDropdownMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
            MenuRow(
                label = stringResource(R.string.home_quick_run),
                icon = R.drawable.ic_glyph_play,
                onClick = {
                    menuOpen = false
                    onRun()
                },
            )
            MenuRow(
                label = stringResource(R.string.home_quick_remove),
                icon = R.drawable.ic_close_line,
                onClick = {
                    menuOpen = false
                    onRemove()
                },
            )
        }
    }
}

/** 빈 칸 '추가': 점선 원 64dp 와 글자. */
@Composable
private fun AddQuickCell(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dashColor = colors.outline
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawRoundRect(
                        color = dashColor,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(size.width / 2),
                        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                    )
                },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = stringResource(R.string.home_quick_add),
            style = QuickLabelStyle,
            color = colors.onSurfaceVariant,
        )
    }
}

/** '추가'를 누르면 뜨는 목록: 아직 퀵 작업이 아닌 작업 중에서 고른다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickTaskPickerSheet(
    candidates: List<TaskWithWebViews>,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .padding(bottom = Spacing.s6),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Text(
                text = stringResource(R.string.quick_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            if (candidates.isEmpty()) {
                Text(
                    text = stringResource(R.string.quick_picker_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(top = Spacing.s3),
                )
                Text(
                    text = stringResource(R.string.quick_picker_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            } else {
                candidates.forEach { item ->
                    Surface(
                        onClick = { onPick(item.task.id) },
                        shape = MaterialTheme.shapes.medium,
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(Spacing.s3),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TaskIcon(item.task)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = Spacing.s3),
                            ) {
                                Text(
                                    text = item.task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = describe(item),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
