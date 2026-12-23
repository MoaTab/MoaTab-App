package com.moatab.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.data.settings.ThemeMode
import com.moatab.app.permission.PermissionRepository
import com.moatab.app.permission.PermissionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    val quickBarScale: StateFlow<Float> = settings.quickBarScale
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1f)

    val quickBarTransparency: StateFlow<Float> = settings.quickBarTransparency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val bootStart: StateFlow<Boolean> = settings.bootStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val keepMedia: StateFlow<Boolean> = settings.keepMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val desktopMode: StateFlow<Boolean> = settings.desktopMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val permissions: StateFlow<PermissionState> = permissionRepository.state

    fun refreshPermissions() = permissionRepository.refresh()

    fun setQuickBarScale(value: Float) {
        viewModelScope.launch { settings.setQuickBarScale(value) }
    }

    fun setQuickBarTransparency(value: Float) {
        viewModelScope.launch { settings.setQuickBarTransparency(value) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setBootStart(value: Boolean) {
        viewModelScope.launch { settings.setBootStart(value) }
    }

    fun setKeepMedia(value: Boolean) {
        viewModelScope.launch { settings.setKeepMedia(value) }
    }

    fun setDesktopMode(value: Boolean) {
        viewModelScope.launch { settings.setDesktopMode(value) }
    }

    /** 오버레이 기본값으로 되돌리기: 퀵 바의 위치(오른쪽 가운데)·크기·투명도. */
    fun resetOverlayDefaults() {
        viewModelScope.launch {
            settings.setQuickBarPosition(QuickBarSide.RIGHT, 0f)
            settings.setQuickBarScale(1f)
            settings.setQuickBarTransparency(0f)
        }
    }
}
