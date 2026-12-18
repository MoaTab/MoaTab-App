package com.moatab.app.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.moatab.app.data.settings.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 기기를 켠 뒤, 설정의 "부팅 시 자동 시작"이 켜져 있고 오버레이 권한이 있으면 오버레이 서비스를 시작한다.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var settings: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (settings.bootStart.first() && OverlayPermission.isGranted(appContext)) {
                    settings.setOverlayEnabled(true)
                    OverlayService.start(appContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
