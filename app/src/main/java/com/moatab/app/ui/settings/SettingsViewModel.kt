package com.moatab.app.ui.settings

import kotlinx.coroutines.flow.first
import com.moatab.app.data.ImportResult
import com.moatab.app.data.DataRepository
import com.moatab.app.billing.PremiumRepository
import android.net.Uri
import com.moatab.app.data.settings.DEFAULT_BAR_TRANSPARENCY
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val data: DataRepository,
    private val premiumRepository: PremiumRepository,
) : ViewModel() {

    /** 작업 목록을 [target] 파일에 내보낸다. 실패하면 null. */
    fun export(target: Uri, onDone: (Int?) -> Unit) {
        viewModelScope.launch { onDone(runCatching { data.export(target) }.getOrNull()) }
    }

    /** [source] 파일의 작업을 더한다. 읽을 수 없으면 null. */
    fun import(source: Uri, onDone: (ImportResult?) -> Unit) {
        viewModelScope.launch {
            onDone(runCatching { data.import(source, premiumRepository.premium.first()) }.getOrNull())
        }
    }

    fun wipe(onDone: () -> Unit) {
        viewModelScope.launch {
            data.wipe()
            onDone()
        }
    }

    val quickBarScale: StateFlow<Float> = settings.quickBarScale
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1f)

    val quickBarTransparency: StateFlow<Float> = settings.quickBarTransparency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DEFAULT_BAR_TRANSPARENCY)

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val bootStart: StateFlow<Boolean> = settings.bootStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val keepMedia: StateFlow<Boolean> = settings.keepMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val desktopMode: StateFlow<Boolean> = settings.desktopMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val adBlock: StateFlow<Boolean> = settings.adBlock
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setAdBlock(value: Boolean) {
        viewModelScope.launch { settings.setAdBlock(value) }
    }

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

    /** 퀵 바의 크기·투명도를 기본값으로 되돌린다. 위치는 그대로 둔다. */
    fun resetOverlayDefaults() {
        viewModelScope.launch {
            settings.setQuickBarScale(1f)
            settings.setQuickBarTransparency(DEFAULT_BAR_TRANSPARENCY)
        }
    }
}
