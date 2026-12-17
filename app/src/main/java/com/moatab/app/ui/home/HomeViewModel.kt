package com.moatab.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.permission.PermissionRepository
import com.moatab.app.permission.PermissionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    val overlayEnabled: StateFlow<Boolean> = settings.overlayEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val permissions: StateFlow<PermissionState> = permissionRepository.state

    fun refreshPermissions() = permissionRepository.refresh()

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setOverlayEnabled(enabled) }
    }
}
