package com.moatab.app.permission

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.moatab.app.overlay.OverlayPermission

/**
 * 권한 하나를 허용받으러 가는 동작을 돌려준다.
 * 결과는 따로 받지 않고, 돌아왔을 때 화면의 onResume 갱신으로 반영한다.
 */
@Composable
fun rememberPermissionRequester(): (AppPermission) -> Unit {
    val context = LocalContext.current
    var notificationAsked by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    return remember(context, notificationLauncher) {
        { permission: AppPermission ->
            when (permission) {
                AppPermission.OVERLAY ->
                    context.startActivitySafely(OverlayPermission.settingsIntent(context))

                AppPermission.NOTIFICATION ->
                    // 13+ 는 처음 한 번만 시스템 팝업이 뜬다. 이미 물었는데도 없으면 설정으로 보낸다.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationAsked) {
                        notificationAsked = true
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivitySafely(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }

                // 이 앱만 대상으로 하는 '배터리 최적화 제외' 요청 창을 띄운다.
                // 설정의 최적화 목록에는 이 앱이 안 보이는 기기가 많아서, 목록으로 보내는 것은 대신하는 길이다.
                // (스토어 정책: REQUEST_IGNORE_BATTERY_OPTIMIZATIONS 는 오버레이처럼 백그라운드 유지가
                // 핵심 기능인 앱에 허용되며, 올릴 때 사용 목적을 신고해야 한다.)
                AppPermission.BATTERY -> requestBatteryExemption(context)
            }
        }
    }
}

private fun requestBatteryExemption(context: Context) {
    val direct = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    try {
        context.startActivity(direct)
    } catch (_: ActivityNotFoundException) {
        // 요청 창이 없는 기기: 최적화 목록 화면으로(그것도 없으면 앱 정보 화면으로).
        context.startActivitySafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    } catch (_: SecurityException) {
        context.startActivitySafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

private fun Context.startActivitySafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // 일부 제조사 기기에는 해당 설정 화면이 없다. 앱 정보 화면으로 대신 보낸다.
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
        )
    }
}
