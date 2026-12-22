package com.moatab.app.split

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * 화면 분할을 돕는 접근성 서비스. 타사 앱이 분할을 켜거나 비율을 정하는 API가 없어서,
 * Android 12 이하에서는 시스템의 '화면 분할' 전역 동작을 호출하고, 저장한 비율은 분할선을 끌어서 맞춘다.
 * 화면 내용은 읽지 않고(canRetrieveWindowContent=false) 이벤트도 쓰지 않는다.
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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: SplitScreenService? = null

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
         * 막 켜져 반반인 분할선을 끌어 위(왼쪽) 앱이 화면의 [ratio] 만큼 차지하게 한다. 서비스가 꺼져 있으면 false.
         * 최소 칸 크기는 시스템이 정해서, 너무 작은 비율은 그 크기에서 멈춘다.
         */
        fun dragDivider(screenWidth: Int, screenHeight: Int, ratio: Float): Boolean {
            val service = instance ?: return false
            val drag = dividerDrag(screenWidth, screenHeight, ratio)
            val path = Path().apply {
                moveTo(drag.startX, drag.startY)
                lineTo(drag.endX, drag.endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0, DRAG_DURATION_MS)
            return service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }

        private const val DRAG_DURATION_MS = 500L

        /** 시스템 접근성 설정 화면을 연다. */
        fun openAccessibilitySettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
