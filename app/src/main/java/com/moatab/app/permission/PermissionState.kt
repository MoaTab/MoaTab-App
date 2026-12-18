package com.moatab.app.permission

/** 오버레이가 안정적으로 동작하려면 필요한 필수 권한 3종. */
enum class AppPermission { OVERLAY, NOTIFICATION, BATTERY }

data class PermissionState(
    val overlay: Boolean,
    val notification: Boolean,
    val batteryExempt: Boolean,
) {
    /** 아직 허용되지 않은 권한(배너·타일 순서와 같음). */
    val missing: List<AppPermission>
        get() = buildList {
            if (!overlay) add(AppPermission.OVERLAY)
            if (!notification) add(AppPermission.NOTIFICATION)
            if (!batteryExempt) add(AppPermission.BATTERY)
        }

    val allGranted: Boolean get() = missing.isEmpty()

    /** 온보딩 '다음'을 켜는 조건: 필수 권한 2종(그리기·알림). 배터리 제외는 권장. */
    val requiredGranted: Boolean get() = overlay && notification

    fun isGranted(permission: AppPermission): Boolean = permission !in missing
}
