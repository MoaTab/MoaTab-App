package com.moatab.app.split

import android.content.pm.PackageManager
import com.moatab.app.MainActivity
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 화면 분할을 돕는 접근성 서비스. 타사 앱이 분할을 켜거나 비율을 정하는 API가 없어서,
 * Android 12 이하에서는 시스템의 '화면 분할' 전역 동작을 호출하고, 저장한 비율은 분할선을 끌어서 맞춘다.
 * 화면 내용은 읽지 않고(canRetrieveWindowContent=false) 창이 바뀐 앱의 패키지 이름만 받는다.
 */
class SplitScreenService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val shown = event?.packageName?.toString() ?: return
        shownPackages.tryEmit(shown)
        if (isAppScreen(shown, event.className?.toString())) {
            lastApp = shown
            appScreens.tryEmit(shown)
        }
    }

    /** 사용자가 '화면'으로 여기는 창인지. 키보드·시스템 창·우리 오버레이 창은 아니다. */
    private fun isAppScreen(shown: String, className: String?): Boolean =
        if (shown == packageName) {
            className == MainActivity::class.java.name
        } else {
            shown == homePackage(this) || packageManager.getLaunchIntentForPackage(shown) != null
        }

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: SplitScreenService? = null

        private val shownPackages = MutableSharedFlow<String>(extraBufferCapacity = 16)

        /** 앱이나 홈 화면이 앞에 뜰 때마다 그 패키지. */
        val appScreens = MutableSharedFlow<String>(extraBufferCapacity = 16)

        /** 마지막으로 앞에 있던 앱이나 홈. 서비스가 꺼져 있었으면 null. */
        var lastApp: String? = null
            private set

        fun homePackage(context: Context): String? = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName

        /**
         * [launch] 로 연 [packageName] 의 창이 뜰 때까지 기다린다. 길어도 [timeoutMs] 까지만 기다리고,
         * 서비스가 꺼져 있으면 알 수 없으므로 [timeoutMs] 를 그대로 기다린다.
         */
        suspend fun awaitWindow(packageName: String?, timeoutMs: Long, launch: () -> Unit) {
            withTimeoutOrNull(timeoutMs) {
                shownPackages.onSubscription { launch() }.first { it == packageName }
            }
        }

        /**
         * 이 서비스가 있어야 분할을 켤 수 있는 버전인지.
         * Android 12L부터는 LAUNCH_ADJACENT만으로 분할되고, '화면 분할' 전역 동작은 시스템이 받지 않는 기기가 있다.
         */
        val isRequired: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2

        /** 사용자가 접근성에서 서비스를 켜 둔 상태인지. */
        val isEnabled: Boolean get() = instance != null

        /** 지금 앞에 있는 앱을 분할 화면 위쪽으로 보낸다. 서비스가 꺼져 있으면 false. */
        fun toggleSplitScreen(): Boolean =
            instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) ?: false

        /**
         * 막 켜져 반반인 분할선을 끌어 위(왼쪽) 앱이 화면의 [ratio] 만큼 차지하게 한다.
         * 분할선을 잡으면 시스템 UI 창 이벤트가 온다. 오지 않으면 놓친 것이라 false 를 돌려준다.
         */
        suspend fun dragDivider(screenWidth: Int, screenHeight: Int, ratio: Float): Boolean {
            val service = instance ?: return false
            val drag = dividerDrag(screenWidth, screenHeight, ratio)
            val path = Path().apply {
                moveTo(drag.startX, drag.startY)
                lineTo(drag.endX, drag.endY)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, DRAG_DURATION_MS))
                .build()
            return withTimeoutOrNull(DRAG_DURATION_MS + DRAG_EVENT_SLACK_MS) {
                shownPackages
                    .onSubscription { service.dispatchGesture(gesture, null, null) }
                    .first { it == SYSTEM_UI_PACKAGE }
            } != null
        }

        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val DRAG_EVENT_SLACK_MS = 100L
        private const val DRAG_DURATION_MS = 250L

        /** 시스템 접근성 설정 화면을 연다. */
        fun openAccessibilitySettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
