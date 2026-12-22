package com.moatab.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.moatab.app.ui.navigation.MoaTabNavHost
import com.moatab.app.ui.theme.MoaTabTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.data.settings.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val mode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // 시스템 바 아이콘 색은 기기 설정이 아니라 앱 테마를 따른다. 바탕은 투명하게 둬 하단 내비게이션 면이 이어지게 한다.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, NAV_SCRIM)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MoaTabTheme(darkTheme = dark) {
                MoaTabNavHost()
            }
        }
    }

    private companion object {
        /** 내비게이션 바 아이콘을 어둡게 못 바꾸는 Android 8.0 미만에서만 쓰이는 바탕. */
        val NAV_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
