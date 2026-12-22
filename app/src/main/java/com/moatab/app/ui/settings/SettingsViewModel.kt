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

    val quickBarSide: StateFlow<QuickBarSide> = settings.quickBarSide
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickBarSide.RIGHT)

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val bootStart: StateFlow<Boolean> = settings.bootStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val keepMedia: StateFlow<Boolean> = settings.keepMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val desktopMode: StateFlow<Boolean> = settings.desktopMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val browserPackage: StateFlow<String?> = settings.browserPackage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val permissions: StateFlow<PermissionState> = permissionRepository.state

    fun refreshPermissions() = permissionRepository.refresh()

    fun setQuickBarSide(side: QuickBarSide) {
        viewModelScope.launch { settings.setQuickBarSide(side) }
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

    fun setBrowserPackage(value: String?) {
        viewModelScope.launch { settings.setBrowserPackage(value) }
    }

    /** 오버레이 기본값으로 되돌리기: 퀵 바 위치를 기본(오른쪽)으로. 창 크기는 저장하지 않으므로 해당 없음. */
    fun resetOverlayDefaults() {
        viewModelScope.launch { settings.setQuickBarSide(QuickBarSide.RIGHT) }
    }
}
