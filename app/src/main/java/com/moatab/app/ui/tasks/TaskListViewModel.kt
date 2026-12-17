package com.moatab.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.TaskWithWebViews
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TaskListUiState(
    val filter: TaskFilter = TaskFilter.ALL,
    val tasks: List<TaskWithWebViews> = emptyList(),
    /** 저장된 작업이 하나라도 있는지(필터와 무관). 빈 상태 문구를 고르는 데 쓴다. */
    val hasAnyTask: Boolean = false,
)

@HiltViewModel
class TaskListViewModel @Inject constructor(
    repository: TaskRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TaskListUiState> =
        combine(repository.observeTasks(), filter) { all, selected ->
            TaskListUiState(
                filter = selected,
                tasks = all.filter { selected.matches(it.task.type) },
                hasAnyTask = all.isNotEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun setFilter(value: TaskFilter) {
        filter.value = value
    }
}
