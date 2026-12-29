package com.moatab.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.billing.canAddTask
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.overlay.OverlayService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    settings: SettingsRepository,
    private val tasks: TaskRepository,
    private val premiumRepository: PremiumRepository,
) : ViewModel() {

    init {
        // 강제 종료 등으로 서비스 없이 켜짐 상태만 남았으면 끈다.
        if (!OverlayService.isRunning) viewModelScope.launch { settings.setOverlayEnabled(false) }
    }

    /** 읽기 전에는 true 로 두어, 산 사람에게 광고 자리가 잠깐 보이지 않게 한다. */
    val premium: StateFlow<Boolean> = premiumRepository.premium
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 새 작업을 만들 수 있으면 [onAllowed], 무료 작업 수를 다 썼으면 [onBlocked]. */
    fun createTask(onAllowed: () -> Unit, onBlocked: () -> Unit) {
        viewModelScope.launch {
            val allowed = canAddTask(tasks.observeTasks().first().size, premiumRepository.premium.first())
            if (allowed) onAllowed() else onBlocked()
        }
    }

    /** 산 적이 없으면 [show]. 온보딩을 마친 뒤 프리미엄을 한 번 소개한다. */
    fun offerPremium(show: () -> Unit) {
        viewModelScope.launch { if (!premiumRepository.premium.first()) show() }
    }

    /** 저장된 값을 읽기 전에는 null. 시작 화면을 정할 때만 쓴다. */
    val onboardingDone: StateFlow<Boolean?> = settings.onboardingDone
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
