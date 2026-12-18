package com.moatab.app.ui.tasks

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.ui.home.QUICK_MAX
import com.moatab.app.ui.taskcreate.ColorSwatch
import com.moatab.app.ui.taskcreate.TITLE_MAX_LENGTH
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing
import com.moatab.app.ui.theme.TaskIconColors

@Composable
fun TaskListRoute(onCreateTask: () -> Unit, viewModel: TaskListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TaskListScreen(
        state = state,
        onFilterChange = viewModel::setFilter,
        onCreateTask = onCreateTask,
        onToggleQuick = viewModel::toggleQuick,
        onDelete = viewModel::delete,
        onEdit = viewModel::edit,
    )
}

/** 작업 목록: 필터(전체 / 웹뷰 / 화면 분할) + 작업 타일. 앱바는 없고 제목만 둔다. */
@Composable
fun TaskListScreen(
    state: TaskListUiState,
    onFilterChange: (TaskFilter) -> Unit,
    onCreateTask: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleQuick: (TaskWithWebViews) -> Unit = {},
    onDelete: (TaskWithWebViews) -> Unit = {},
    onEdit: (TaskWithWebViews, String, Int) -> Unit = { _, _, _ -> },
) {
    // 누른 작업의 id. 목록이 바뀌어도 같은 작업을 가리키게 id 로 들고 있는다.
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }
    val toEdit = state.tasks.firstOrNull { it.task.id == editId }
    val selected = state.tasks.firstOrNull { it.task.id == selectedId }
    val toDelete = state.tasks.firstOrNull { it.task.id == confirmDeleteId }

    Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.tab_tasks),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = Spacing.s4, end = Spacing.s4, top = Spacing.s4),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4, vertical = Spacing.s3),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            TaskFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(stringResource(filter.labelRes())) },
                )
            }
        }

        if (state.tasks.isEmpty()) {
            EmptyState(hasAnyTask = state.hasAnyTask)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = Spacing.s4, end = Spacing.s4, top = Spacing.s2, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                items(state.tasks, key = { it.task.id }) { item ->
                    TaskTile(item, onClick = { selectedId = item.task.id })
                }
            }
        }
    }

        ExtendedFloatingActionButton(
            onClick = onCreateTask,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.task_create_fab)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.s4),
        )
    }

    if (selected != null) {
        TaskActionsSheet(
            item = selected,
            quickFull = state.quickCount >= QUICK_MAX,
            onToggleQuick = {
                onToggleQuick(selected)
                selectedId = null
            },
            onEdit = {
                editId = selected.task.id
                selectedId = null
            },
            onDelete = {
                confirmDeleteId = selected.task.id
                selectedId = null
            },
            onDismiss = { selectedId = null },
        )
    }
    if (toEdit != null) {
        TaskEditDialog(
            item = toEdit,
            onSave = { title, color ->
                onEdit(toEdit, title, color)
                editId = null
            },
            onDismiss = { editId = null },
        )
    }
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text(stringResource(R.string.task_delete_title, toDelete.task.title)) },
            text = { Text(stringResource(R.string.task_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(toDelete)
                    confirmDeleteId = null
                }) { Text(stringResource(R.string.task_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text(stringResource(R.string.task_delete_cancel)) }
            },
        )
    }
}

/** 작업을 누르면 나오는 시트: 퀵 작업 넣기/빼기, 삭제. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskActionsSheet(
    item: TaskWithWebViews,
    quickFull: Boolean,
    onToggleQuick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isQuick = item.task.quickSlot != null
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .padding(bottom = Spacing.s6),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Text(
                text = item.task.title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ActionRow(
                label = stringResource(
                    if (isQuick) R.string.task_action_quick_remove else R.string.task_action_quick_add,
                ),
                hint = if (!isQuick && quickFull) stringResource(R.string.task_action_quick_full) else null,
                enabled = isQuick || !quickFull,
                onClick = onToggleQuick,
            )
            ActionRow(
                label = stringResource(R.string.task_action_edit),
                hint = null,
                enabled = true,
                onClick = onEdit,
            )
            ActionRow(
                label = stringResource(R.string.task_action_delete),
                hint = null,
                enabled = true,
                destructive = true,
                onClick = onDelete,
            )
        }
    }
}

/** 이름과 아이콘 색을 고치는 대화상자. 배치·주소·앱은 지우고 다시 만들어서 바꾼다. */
@Composable
private fun TaskEditDialog(item: TaskWithWebViews, onSave: (String, Int) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(item.task.title) }
    var color by remember { mutableIntStateOf(item.task.iconColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_edit_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(TITLE_MAX_LENGTH) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.task_create_name_label)) },
                    supportingText = { Text("${title.length}/$TITLE_MAX_LENGTH") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.task_create_icon_color),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = Spacing.s3, bottom = Spacing.s2),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    repeat(TaskIconColors.COUNT) { index ->
                        ColorSwatch(index = index, selected = index == color, onClick = { color = index })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, color) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.task_edit_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.task_delete_cancel)) } },
    )
}

@Composable
private fun ActionRow(label: String, hint: String?, enabled: Boolean, onClick: () -> Unit, destructive: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s4)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    !enabled -> colors.outline
                    destructive -> colors.error
                    else -> colors.onSurface
                },
            )
            if (hint != null) {
                Text(text = hint, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

private fun TaskFilter.labelRes(): Int = when (this) {
    TaskFilter.ALL -> R.string.task_filter_all
    TaskFilter.WEBVIEW -> R.string.task_type_webview
    TaskFilter.SPLIT -> R.string.task_type_split
}

@Composable
private fun EmptyState(hasAnyTask: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(
                    if (hasAnyTask) R.string.task_empty_filtered_title else R.string.task_empty_title,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!hasAnyTask) {
                Text(
                    text = stringResource(R.string.task_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = Spacing.s1),
                )
            }
        }
    }
}

@Composable
private fun TaskTile(item: TaskWithWebViews, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TaskIcon(item.task)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.s3),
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
            TypeChip(item.task.type)
        }
    }
}

/** 작업 아이콘: 올린 이미지가 있으면 그 이미지, 아니면 이름 첫 글자와 색. (파비콘은 아직 없다.) */
@Composable
internal fun TaskIcon(task: TaskEntity, size: Dp = Sizes.railItem) {
    val image = rememberTaskIconBitmap(if (task.iconKind == IconKind.IMAGE) task.iconImageFile else null)
    val color = TaskIconColors.get(task.iconColor)
    Surface(shape = CircleShape, color = color.background, modifier = Modifier.size(size)) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = task.title.firstOrNull()?.toString().orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = color.content,
                )
            }
        }
    }
}

@Composable
private fun TypeChip(type: TaskType) {
    val colors = MaterialTheme.colorScheme
    val (container, content, label) = when (type) {
        TaskType.WEBVIEW -> Triple(colors.primaryContainer, colors.onPrimaryContainer, R.string.task_type_webview)
        TaskType.SPLIT -> Triple(colors.tertiaryContainer, colors.onTertiaryContainer, R.string.task_type_split)
    }
    Surface(shape = MaterialTheme.shapes.small, color = container) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = content,
            modifier = Modifier.padding(horizontal = Spacing.s2, vertical = Spacing.s1),
        )
    }
}

/** 작업 설명은 입력받지 않고 자동으로 만든다. 웹뷰: URL · 표시 형태, 화면 분할: 위 앱 · 아래 앱. */
@Composable
internal fun describe(item: TaskWithWebViews): String {
    val task = item.task
    return when (task.type) {
        TaskType.WEBVIEW -> {
            val views = item.webViews.sortedBy { it.position }
            val first = views.firstOrNull() ?: return ""
            val url = displayUrl(first.url)
            val display = stringResource(first.display.labelRes())
            if (views.size > 1) {
                stringResource(R.string.task_desc_webview_more, url, views.size - 1, display)
            } else {
                stringResource(R.string.task_desc_webview, url, display)
            }
        }
        TaskType.SPLIT -> stringResource(
            R.string.task_desc_split,
            task.splitTopLabel ?: stringResource(R.string.task_desc_unknown_app),
            task.splitBottomLabel ?: stringResource(R.string.task_desc_unknown_app),
        )
    }
}

private fun OverlayDisplay.labelRes(): Int = when (this) {
    OverlayDisplay.BOTTOM_SHEET -> R.string.overlay_display_bottom_sheet
    OverlayDisplay.DRAWER -> R.string.overlay_display_drawer
    OverlayDisplay.POPUP -> R.string.overlay_display_popup
}

private fun previewTasks() = listOf(
    TaskWithWebViews(
        task = TaskEntity(id = 1, title = "유튜브 쇼츠", type = TaskType.WEBVIEW, iconColor = 0, createdAt = 0),
        webViews = listOf(
            TaskWebViewEntity(
                id = 1, taskId = 1, url = "https://m.youtube.com/shorts/", display = OverlayDisplay.BOTTOM_SHEET,
                x = 0f, y = 0.4f, width = 1f, height = 0.6f, position = 0,
            ),
        ),
    ),
    TaskWithWebViews(
        task = TaskEntity(
            id = 2, title = "게임 + 메신저", type = TaskType.SPLIT, iconColor = 1, createdAt = 0,
            splitTopLabel = "방치형 게임", splitBottomLabel = "메신저", splitRatio = 0.6f,
        ),
        webViews = emptyList(),
    ),
)

@Preview(showBackground = true)
@Composable
private fun TaskListPreview() {
    MoaTabTheme {
        TaskListScreen(
            state = TaskListUiState(tasks = previewTasks(), hasAnyTask = true),
            onFilterChange = {},
            onCreateTask = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskListEmptyPreview() {
    MoaTabTheme { TaskListScreen(state = TaskListUiState(), onFilterChange = {}, onCreateTask = {}) }
}

/** 홈 작업 목록의 한 줄 설명: 웹뷰는 첫 주소만, 화면 분할은 `앱 A + 앱 B`. */
@Composable
internal fun describeShort(item: TaskWithWebViews): String {
    val task = item.task
    return when (task.type) {
        TaskType.WEBVIEW -> item.webViews.minByOrNull { it.position }?.let { displayUrl(it.url) }.orEmpty()
        TaskType.SPLIT -> stringResource(
            R.string.task_desc_split,
            task.splitTopLabel ?: stringResource(R.string.task_desc_unknown_app),
            task.splitBottomLabel ?: stringResource(R.string.task_desc_unknown_app),
        )
    }
}
