package com.moatab.app.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.tasks.describe
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing

private sealed interface QuickEntry {
    data class Item(val task: TaskWithWebViews) : QuickEntry
    data object Add : QuickEntry
}

/**
 * 홈 아래쪽 퀵 작업 레일: 가로 전체 폭, 한 페이지에 [QUICK_PAGE_SIZE]개.
 * 칸에는 동작이 없고, 비어 있는 칸 '추가'만 누를 수 있다.
 */
@Composable
internal fun QuickRail(
    tasks: List<TaskWithWebViews>,
    canAdd: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = tasks.map<TaskWithWebViews, QuickEntry> { QuickEntry.Item(it) } +
        if (canAdd) listOf(QuickEntry.Add) else emptyList()
    val pages = entries.chunked(QUICK_PAGE_SIZE)
    if (pages.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.s4),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                pages[page].forEach { entry ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        when (entry) {
                            is QuickEntry.Item -> QuickTaskChip(entry.task)
                            QuickEntry.Add -> AddQuickChip(onClick = onAddClick)
                        }
                    }
                }
                // 마지막 페이지는 칸이 모자라니 빈 자리를 채워 칸 폭을 같게 맞춘다.
                repeat(QUICK_PAGE_SIZE - pages[page].size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (pages.size > 1) {
            Row(
                modifier = Modifier.padding(top = Spacing.s2),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
            ) {
                repeat(pages.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = if (index == pagerState.currentPage) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

/** 퀵 작업 칸: 캡슐 폭 = 원형 아이콘 폭, 제목만(최대 2줄). */
@Composable
private fun QuickTaskChip(item: TaskWithWebViews) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = colors.surfaceContainer, modifier = Modifier.width(Sizes.quickSlot)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = Spacing.s3, horizontal = Spacing.s1),
        ) {
            TaskIcon(item.task)
            Spacer(Modifier.height(Spacing.s1))
            Text(
                text = item.task.title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 빈 퀵 작업 칸 '추가'. */
@Composable
private fun AddQuickChip(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceContainer,
        modifier = Modifier.width(Sizes.quickSlot),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = Spacing.s3, horizontal = Spacing.s1),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHighest,
                modifier = Modifier.size(Sizes.railItem),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s1))
            Text(
                text = stringResource(R.string.home_quick_add),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
        }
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
    ModalBottomSheet(onDismissRequest = onDismiss) {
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
                        color = colors.surfaceContainer,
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
