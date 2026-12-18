package com.moatab.app.permission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionStateTest {

    @Test
    fun allGranted_whenNothingMissing() {
        val state = PermissionState(overlay = true, notification = true, batteryExempt = true)
        assertTrue(state.allGranted)
        assertTrue(state.missing.isEmpty())
    }

    @Test
    fun missing_keepsTileOrder() {
        val state = PermissionState(overlay = false, notification = true, batteryExempt = false)
        assertFalse(state.allGranted)
        assertEquals(listOf(AppPermission.OVERLAY, AppPermission.BATTERY), state.missing)
        assertFalse(state.isGranted(AppPermission.OVERLAY))
        assertTrue(state.isGranted(AppPermission.NOTIFICATION))
    }

    @Test
    fun requiredGranted_ignoresBattery() {
        assertTrue(PermissionState(overlay = true, notification = true, batteryExempt = false).requiredGranted)
        assertFalse(PermissionState(overlay = true, notification = false, batteryExempt = true).requiredGranted)
    }
}
