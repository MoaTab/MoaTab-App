package com.moatab.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.data.local.TaskGroupEntity
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.icon.TaskIconStore
import com.moatab.app.ui.home.QUICK_MAX
import com.moatab.app.ui.home.nextQuickSlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 작업 목록 한 구역: 그룹 하나(또는 [group] 이 null 인 '미분류')와 그 안의 작업들. */
data class TaskSection(
    val group: TaskGroupEntity?,
    val tasks: List<TaskWithWebViews>,
)

data class TaskListUiState(
    val filter: TaskFilter = TaskFilter.ALL,
    /** 필터에 맞는 작업 전부. */
    val tasks: List<TaskWithWebViews> = emptyList(),
    /** 그룹 순서대로, 맨 끝에 미분류. 작업이 없는 그룹도 포함한다. */
    val sections: List<TaskSection> = emptyList(),
    val groups: List<TaskGroupEntity> = emptyList(),
    /** 저장된 작업이 하나라도 있는지(필터와 무관). 빈 상태 문구를 고르는 데 쓴다. */
    val hasAnyTask: Boolean = false,
    /** 퀵 작업으로 쓰는 작업 수(전체 기준). 가득 찼으면 더 추가할 수 없다. */
    val quickCount: Int = 0,
    /** 유형 탭에 보여 줄 작업 수(고른 탭과 무관). */
    val counts: Map<TaskFilter, Int> = emptyMap(),
)

/** 작업을 그룹별로 나눈다. 그룹 순서를 지키고 미분류를 맨 끝에 둔다. 없는 그룹을 가리키는 작업은 미분류로 본다. */
fun buildSections(groups: List<TaskGroupEntity>, tasks: List<TaskWithWebViews>): List<TaskSection> {
    val ids = groups.map { it.id }.toSet()
    val byGroup = tasks.groupBy { it.task.groupId?.takeIf { id -> id in ids } }
    return groups.map { TaskSection(it, byGroup[it.id].orEmpty()) } + TaskSection(null, byGroup[null].orEmpty())
}

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val iconStore: TaskIconStore,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TaskListUiState> =
        combine(repository.observeTasks(), repository.observeGroups(), filter) { all, groups, selected ->
            val filtered = all.filter { selected.matches(it.task.type) }
            TaskListUiState(
                filter = selected,
                tasks = filtered,
                sections = buildSections(groups, filtered),
                groups = groups,
                hasAnyTask = all.isNotEmpty(),
                quickCount = all.count { it.task.quickSlot != null },
                counts = TaskFilter.entries.associateWith { f -> all.count { f.matches(it.task.type) } },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun setFilter(value: TaskFilter) {
        filter.value = value
    }

    /** 목록에서 바로 실행하면 오버레이도 함께 켜진다. */
    fun markOverlayOn() {
        viewModelScope.launch {
            if (!settings.overlayEnabled.first()) settings.setOverlayEnabled(true)
        }
    }

    /** 퀵 작업에서 빼고(슬롯 null), 아니면 맨 뒤에 넣는다. 가득 찼으면 넣지 않는다. */
    fun toggleQuick(item: TaskWithWebViews) {
        viewModelScope.launch {
            if (item.task.quickSlot != null) {
                repository.setQuickSlot(item.task.id, null)
            } else {
                val used = repository.observeTasks().first().mapNotNull { it.task.quickSlot }
                if (used.size >= QUICK_MAX) return@launch
                repository.setQuickSlot(item.task.id, nextQuickSlot(used))
            }
        }
    }

    /** 이름과 아이콘 색을 고친다. 이름이 비어 있으면 무시한다. */
    fun edit(item: TaskWithWebViews, title: String, iconColor: Int) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.updateNameAndColor(item.task.id, trimmed, iconColor) }
    }

    fun delete(item: TaskWithWebViews) {
        viewModelScope.launch {
            repository.delete(item.task)
            iconStore.delete(item.task.iconImageFile)
        }
    }

    /** 새 그룹을 맨 아래에 만든다. 이름이 비어 있으면 무시한다. */
    fun createGroup(name: String) {
        val trimmed = name.trim().take(GROUP_NAME_MAX)
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val next = (repository.observeGroups().first().maxOfOrNull { it.position } ?: -1) + 1
            repository.addGroup(trimmed, next)
        }
    }

    fun renameGroup(group: TaskGroupEntity, name: String) {
        val trimmed = name.trim().take(GROUP_NAME_MAX)
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.renameGroup(group.id, trimmed) }
    }

    fun deleteGroup(group: TaskGroupEntity) {
        viewModelScope.launch { repository.deleteGroup(group.id) }
    }

    fun setGroupCollapsed(group: TaskGroupEntity, collapsed: Boolean) {
        viewModelScope.launch { repository.setGroupCollapsed(group.id, collapsed) }
    }

    /** 작업을 그룹에 넣는다. [groupId] 가 null 이면 미분류로 보낸다. */
    fun moveTask(item: TaskWithWebViews, groupId: Long?) {
        viewModelScope.launch { repository.setGroup(item.task.id, groupId) }
    }

    companion object {
        const val GROUP_NAME_MAX = 20
    }
}
