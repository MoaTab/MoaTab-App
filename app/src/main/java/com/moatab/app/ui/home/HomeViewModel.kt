package com.moatab.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.permission.PermissionRepository
import com.moatab.app.permission.PermissionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 홈 퀵 작업 레일에 필요한 값. */
data class QuickState(
    /** 슬롯 번호 순서로 정렬된 퀵 작업. */
    val tasks: List<TaskWithWebViews> = emptyList(),
    /** 퀵 작업 여부와 상관없이 모든 작업(홈 작업 목록용). */
    val all: List<TaskWithWebViews> = emptyList(),
    /** 퀵 작업이 아닌 작업들(추가 목록에 보여준다). */
    val candidates: List<TaskWithWebViews> = emptyList(),
    val canAdd: Boolean = true,
    val premium: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val permissionRepository: PermissionRepository,
    private val taskRepository: TaskRepository,
    premiumRepository: PremiumRepository,
) : ViewModel() {

    val overlayEnabled: StateFlow<Boolean> = settings.overlayEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val overlayStartedAt: StateFlow<Long?> = settings.overlayStartedAt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val quickBarSide: StateFlow<QuickBarSide> = settings.quickBarSide
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickBarSide.RIGHT)

    val permissions: StateFlow<PermissionState> = permissionRepository.state

    fun refreshPermissions() = permissionRepository.refresh()

    val quickState: StateFlow<QuickState> = taskRepository.observeTasks()
        .combine(premiumRepository.premium) { all, premium ->
            val quick = all.filter { it.task.quickSlot != null }.sortedBy { it.task.quickSlot }
            QuickState(
                tasks = quick,
                all = all,
                candidates = all.filter { it.task.quickSlot == null },
                canAdd = canAddQuick(quick.size, premium),
                premium = premium,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickState())

    /** 작업을 퀵 작업 맨 뒤에 넣는다. 가득 찼으면 무시. */
    fun addQuickTask(taskId: Long) {
        val current = quickState.value
        if (!current.canAdd) return
        viewModelScope.launch {
            val slot = nextQuickSlot(current.tasks.mapNotNull { it.task.quickSlot })
            taskRepository.setQuickSlot(taskId, slot)
        }
    }

    /** 작업을 퀵 작업에서 뺀다. */
    fun removeQuickTask(taskId: Long) {
        viewModelScope.launch { taskRepository.setQuickSlot(taskId, null) }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setOverlayEnabled(enabled) }
    }
}
