package com.moatab.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.TaskRepository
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

data class TaskListUiState(
    val filter: TaskFilter = TaskFilter.ALL,
    val tasks: List<TaskWithWebViews> = emptyList(),
    /** 저장된 작업이 하나라도 있는지(필터와 무관). 빈 상태 문구를 고르는 데 쓴다. */
    val hasAnyTask: Boolean = false,
    /** 퀵 작업으로 쓰는 작업 수(전체 기준). 가득 찼으면 더 추가할 수 없다. */
    val quickCount: Int = 0,
)

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val iconStore: TaskIconStore,
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TaskListUiState> =
        combine(repository.observeTasks(), filter) { all, selected ->
            TaskListUiState(
                filter = selected,
                tasks = all.filter { selected.matches(it.task.type) },
                hasAnyTask = all.isNotEmpty(),
                quickCount = all.count { it.task.quickSlot != null },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun setFilter(value: TaskFilter) {
        filter.value = value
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
}
