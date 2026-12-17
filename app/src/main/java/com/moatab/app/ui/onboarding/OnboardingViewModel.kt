package com.moatab.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.permission.PermissionRepository
import com.moatab.app.permission.PermissionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    val permissions: StateFlow<PermissionState> = permissionRepository.state

    fun refreshPermissions() = permissionRepository.refresh()

    /** 온보딩 완료를 저장한 뒤 [onDone]. 다음 실행부터 온보딩을 건너뛴다. */
    fun complete(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.setOnboardingDone(true)
            onDone()
        }
    }
}
