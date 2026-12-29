package com.moatab.app

import com.moatab.app.ui.common.SplitAccessibilityGuide
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import android.content.Intent
import android.content.Context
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
import androidx.lifecycle.lifecycleScope
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.data.settings.SettingsRepository
import kotlinx.coroutines.launch
import com.moatab.app.data.settings.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var premium: PremiumRepository

    /** 오버레이에서 화면 분할을 실행하려다 서비스가 꺼져 있어 안내를 띄워야 하는지. */
    private var showSplitGuide by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) showSplitGuide = intent.getBooleanExtra(EXTRA_SPLIT_GUIDE, false)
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
                if (showSplitGuide) SplitAccessibilityGuide(onDismiss = { showSplitGuide = false })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 다른 기기에서 샀거나 환불된 것을 화면에 돌아올 때마다 다시 확인한다.
        lifecycleScope.launch { premium.refresh() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SPLIT_GUIDE, false)) showSplitGuide = true
    }

    companion object {
        private const val EXTRA_SPLIT_GUIDE = "split_guide"

        /** 화면 분할 접근성 안내를 띄운 앱 화면. */
        fun splitGuideIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_SPLIT_GUIDE, true)

        /** 내비게이션 바 아이콘을 어둡게 못 바꾸는 Android 8.0 미만에서만 쓰이는 바탕. */
        private val NAV_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
