package com.moatab.app.ui.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGroupEntity
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.ui.home.QUICK_MAX
import com.moatab.app.ui.taskcreate.ColorSwatch
import com.moatab.app.ui.taskcreate.TITLE_MAX_LENGTH
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Spacing
import com.moatab.app.ui.theme.TaskIconColors

// 캔버스 "작업 목록" 디자인(390x844)의 글자 수치를 그대로 옮긴 스타일.
private val ScreenTitle = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Bold)
private val ScreenSub = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val FilterLabel = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
private val GroupName = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)
private val GroupCount = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal)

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
        onCreateGroup = viewModel::createGroup,
        onRenameGroup = viewModel::renameGroup,
        onDeleteGroup = viewModel::deleteGroup,
        onToggleGroup = viewModel::setGroupCollapsed,
        onMoveTask = viewModel::moveTask,
    )
}

/**
 * 작업 목록: 제목과 '총 N개', 폴더 추가·작업 만들기 버튼, 필터(전체 / 웹뷰 / 화면 분할),
 * 그룹별로 접고 펴는 구역(맨 끝은 미분류).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskListScreen(
    state: TaskListUiState,
    onFilterChange: (TaskFilter) -> Unit,
    onCreateTask: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleQuick: (TaskWithWebViews) -> Unit = {},
    onDelete: (TaskWithWebViews) -> Unit = {},
    onEdit: (TaskWithWebViews, String, Int) -> Unit = { _, _, _ -> },
    onCreateGroup: (String) -> Unit = {},
    onRenameGroup: (TaskGroupEntity, String) -> Unit = { _, _ -> },
    onDeleteGroup: (TaskGroupEntity) -> Unit = {},
    onToggleGroup: (TaskGroupEntity, Boolean) -> Unit = { _, _ -> },
    onMoveTask: (TaskWithWebViews, Long?) -> Unit = { _, _ -> },
) {
    // 누른 작업·그룹의 id. 목록이 바뀌어도 같은 대상을 가리키게 id 로 들고 있는다.
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var movingId by remember { mutableStateOf<Long?>(null) }
    var creatingGroup by remember { mutableStateOf(false) }
    var groupMenuId by remember { mutableStateOf<Long?>(null) }
    var renamingGroupId by remember { mutableStateOf<Long?>(null) }
    var deletingGroupId by remember { mutableStateOf<Long?>(null) }
    // 미분류는 DB 에 행이 없어 접힘 상태를 화면에서만 들고 있는다.
    var uncategorizedCollapsed by remember { mutableStateOf(false) }

    val toEdit = state.tasks.firstOrNull { it.task.id == editId }
    val selected = state.tasks.firstOrNull { it.task.id == selectedId }
    val toDelete = state.tasks.firstOrNull { it.task.id == confirmDeleteId }
    val moving = state.tasks.firstOrNull { it.task.id == movingId }
    val groupMenu = state.groups.firstOrNull { it.id == groupMenuId }
    val renaming = state.groups.firstOrNull { it.id == renamingGroupId }
    val deletingGroup = state.groups.firstOrNull { it.id == deletingGroupId }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 24.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tab_tasks),
                    style = ScreenTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.task_list_count, state.tasks.size),
                    style = ScreenSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HeaderButton(R.drawable.ic_folder_add, stringResource(R.string.task_group_add)) { creatingGroup = true }
            HeaderButton(R.drawable.ic_plus_line, stringResource(R.string.task_create_fab), onCreateTask)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilter.entries.forEach { filter ->
                FilterPill(
                    label = stringResource(filter.labelRes()),
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                )
            }
        }

        if (state.tasks.isEmpty() && state.groups.isEmpty()) {
            EmptyState(hasAnyTask = state.hasAnyTask)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.sections, key = { it.group?.id ?: -1L }) { section ->
                    val group = section.group
                    val collapsed = if (group != null) group.collapsed else uncategorizedCollapsed
                    val name = group?.name ?: stringResource(R.string.task_group_uncategorized)
                    Column {
                        SectionHeader(
                            name = name,
                            count = section.tasks.size,
                            expanded = !collapsed && section.tasks.isNotEmpty(),
                            onToggle = {
                                if (group != null) onToggleGroup(group, !collapsed) else uncategorizedCollapsed = !collapsed
                            },
                            onLongClick = group?.let { { groupMenuId = it.id } },
                        )
                        if (!collapsed && section.tasks.isNotEmpty()) {
                            TaskRowCard(modifier = Modifier.padding(horizontal = 4.dp)) {
                                Column {
                                    section.tasks.forEachIndexed { index, item ->
                                        if (index > 0) RowDivider()
                                        TaskRow(
                                            item = item,
                                            subtitle = describe(item),
                                            onMore = { selectedId = item.task.id },
                                            onClick = { selectedId = item.task.id },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selected != null) {
        TaskActionsSheet(
            item = selected,
            quickFull = state.quickCount >= QUICK_MAX,
            onToggleQuick = {
                onToggleQuick(selected)
                selectedId = null
            },
            onMove = {
                movingId = selected.task.id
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
    if (moving != null) {
        MoveSheet(
            groups = state.groups,
            currentGroupId = moving.task.groupId,
            onPick = {
                onMoveTask(moving, it)
                movingId = null
            },
            onDismiss = { movingId = null },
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
    if (creatingGroup) {
        GroupNameDialog(
            title = stringResource(R.string.task_group_create_title),
            initial = "",
            confirmLabel = stringResource(R.string.task_group_create_confirm),
            onConfirm = {
                onCreateGroup(it)
                creatingGroup = false
            },
            onDismiss = { creatingGroup = false },
        )
    }
    if (groupMenu != null) {
        GroupActionsSheet(
            group = groupMenu,
            onRename = {
                renamingGroupId = groupMenu.id
                groupMenuId = null
            },
            onDelete = {
                deletingGroupId = groupMenu.id
                groupMenuId = null
            },
            onDismiss = { groupMenuId = null },
        )
    }
    if (renaming != null) {
        GroupNameDialog(
            title = stringResource(R.string.task_group_rename),
            initial = renaming.name,
            confirmLabel = stringResource(R.string.task_edit_save),
            onConfirm = {
                onRenameGroup(renaming, it)
                renamingGroupId = null
            },
            onDismiss = { renamingGroupId = null },
        )
    }
    if (deletingGroup != null) {
        AlertDialog(
            onDismissRequest = { deletingGroupId = null },
            title = { Text(stringResource(R.string.task_group_delete_title, deletingGroup.name)) },
            text = { Text(stringResource(R.string.task_group_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteGroup(deletingGroup)
                    deletingGroupId = null
                }) { Text(stringResource(R.string.task_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingGroupId = null }) { Text(stringResource(R.string.task_delete_cancel)) }
            },
        )
    }
}

/** 머리줄 오른쪽 44dp 둥근 버튼. */
@Composable
private fun HeaderButton(iconRes: Int, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** 필터 알약: 높이 36dp, 선택되면 주색 바탕+흰 글자. */
@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.primary else colors.surfaceContainer,
        modifier = Modifier.height(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = label,
                style = FilterLabel,
                color = if (selected) colors.onPrimary else colors.onSurface,
            )
        }
    }
}

/** 구역 머리줄(44dp): 그룹 이름, 개수, 오른쪽 끝 접기/펴기 화살표. 길게 누르면 그룹 메뉴. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SectionHeader(
    name: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .combinedClickable(onClick = onToggle, onLongClick = onLongClick)
            .padding(horizontal = 20.dp),
    ) {
        Text(text = name, style = GroupName, color = colors.onSurface)
        Text(text = count.toString(), style = GroupCount, color = colors.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Icon(
            painter = painterResource(if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = stringResource(
                if (expanded) R.string.task_group_collapse else R.string.task_group_expand,
                name,
            ),
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 작업을 누르면 나오는 시트: 퀵 작업 넣기/빼기, 그룹 옮기기, 수정, 삭제. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskActionsSheet(
    item: TaskWithWebViews,
    quickFull: Boolean,
    onToggleQuick: () -> Unit,
    onMove: () -> Unit,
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
                label = stringResource(R.string.task_action_move),
                hint = null,
                enabled = true,
                onClick = onMove,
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

/** 옮길 그룹을 고르는 시트. 맨 아래에 미분류. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoveSheet(
    groups: List<TaskGroupEntity>,
    currentGroupId: Long?,
    onPick: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .padding(bottom = Spacing.s6),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Text(
                text = stringResource(R.string.task_move_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            groups.forEach { group ->
                ActionRow(
                    label = group.name,
                    hint = null,
                    enabled = group.id != currentGroupId,
                    onClick = { onPick(group.id) },
                )
            }
            ActionRow(
                label = stringResource(R.string.task_group_uncategorized),
                hint = null,
                enabled = currentGroupId != null,
                onClick = { onPick(null) },
            )
        }
    }
}

/** 그룹 머리줄을 길게 누르면 나오는 시트: 이름 바꾸기, 그룹 지우기. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupActionsSheet(
    group: TaskGroupEntity,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .padding(bottom = Spacing.s6),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ActionRow(label = stringResource(R.string.task_group_rename), hint = null, enabled = true, onClick = onRename)
            ActionRow(
                label = stringResource(R.string.task_group_delete),
                hint = null,
                enabled = true,
                destructive = true,
                onClick = onDelete,
            )
        }
    }
}

/** 그룹 이름을 입력하는 대화상자(만들기·이름 바꾸기 공통). */
@Composable
private fun GroupNameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(TaskListViewModel.GROUP_NAME_MAX) },
                singleLine = true,
                label = { Text(stringResource(R.string.task_group_name_label)) },
                supportingText = { Text("${name.length}/${TaskListViewModel.GROUP_NAME_MAX}") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.task_delete_cancel)) } },
    )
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
    OverlayDisplay.BOTTOM_SHEET -> R.string.task_desc_display_bottom_sheet
    OverlayDisplay.DRAWER -> R.string.task_desc_display_drawer
    OverlayDisplay.POPUP -> R.string.task_desc_display_popup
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
            state = previewTasks().let { TaskListUiState(tasks = it, sections = buildSections(emptyList(), it), hasAnyTask = true) },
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
