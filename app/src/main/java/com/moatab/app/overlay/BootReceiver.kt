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
                // 기기가 꺼지면 서비스도 끝났다. 꺼져 있던 시간이 실행 시간에 들어가지 않게 먼저 끈다.
                // 이 알림은 늦게 오기도 해서, 그 사이 직접 켠 경우는 건드리지 않는다.
                if (!OverlayService.isRunning) settings.setOverlayEnabled(false)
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
