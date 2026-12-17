package com.moatab.app.permission

import android.content.Context
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.moatab.app.overlay.OverlayPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 필수 권한 상태. 권한은 시스템 설정 화면에서 바뀌므로 화면이 다시 보일 때(onResume)
 * [refresh]를 불러 갱신한다.
 */
@Singleton
class PermissionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _state = MutableStateFlow(read())
    val state: StateFlow<PermissionState> = _state.asStateFlow()

    fun refresh() {
        _state.value = read()
    }

    private fun read(): PermissionState {
        val powerManager = context.getSystemService(PowerManager::class.java)
        return PermissionState(
            overlay = OverlayPermission.isGranted(context),
            notification = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            batteryExempt = powerManager.isIgnoringBatteryOptimizations(context.packageName),
        )
    }
}
