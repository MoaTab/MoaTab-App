package com.moatab.app.data.settings

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** 앱 설정(DataStore). 작업 데이터는 Room, 단순 설정값은 여기. */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** 사용자가 홈 전원 버튼으로 오버레이를 켜 두었는지. */
    val overlayEnabled: Flow<Boolean> = dataStore.data.map { it[Keys.OVERLAY_ENABLED] ?: false }

    /** 첫 실행 온보딩을 마쳤는지. 마치면 다음 실행부터 온보딩을 건너뛴다. */
    val onboardingDone: Flow<Boolean> = dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    /** 퀵 작업 바가 붙는 화면 가장자리. 기본은 오른쪽. */
    val quickBarSide: Flow<QuickBarSide> = dataStore.data.map { QuickBarSide.fromKey(it[Keys.QUICK_BAR_SIDE]) }

    suspend fun setQuickBarSide(side: QuickBarSide) {
        dataStore.edit { it[Keys.QUICK_BAR_SIDE] = side.key }
    }

    /** 퀵 작업 바의 세로 위치. 화면 가운데에서 떨어진 거리를 화면 높이로 나눈 값(위가 음수). */
    val quickBarOffset: Flow<Float> = dataStore.data.map { it[Keys.QUICK_BAR_OFFSET] ?: 0f }

    /** 퀵 작업 바를 끌어다 놓은 자리를 저장한다. */
    suspend fun setQuickBarPosition(side: QuickBarSide, offset: Float) {
        dataStore.edit {
            it[Keys.QUICK_BAR_SIDE] = side.key
            it[Keys.QUICK_BAR_OFFSET] = offset
        }
    }

    /** 화면 테마(시스템/라이트/다크). */
    val themeMode: Flow<ThemeMode> = dataStore.data.map { ThemeMode.fromKey(it[Keys.THEME_MODE]) }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    /** 부팅 시 오버레이 자동 시작. BootReceiver 가 읽는다. */
    val bootStart: Flow<Boolean> = dataStore.data.map { it[Keys.BOOT_START] ?: false }

    suspend fun setBootStart(value: Boolean) {
        dataStore.edit { it[Keys.BOOT_START] = value }
    }

    /** 창이 가려져도 미디어 계속 재생. 기본 켜짐. */
    val keepMedia: Flow<Boolean> = dataStore.data.map { it[Keys.KEEP_MEDIA] ?: true }

    suspend fun setKeepMedia(value: Boolean) {
        dataStore.edit { it[Keys.KEEP_MEDIA] = value }
    }

    /** 웹 창의 광고 차단. 프리미엄에서만 적용되고 기본은 켜짐. */
    val adBlock: Flow<Boolean> = dataStore.data.map { it[Keys.AD_BLOCK] ?: true }

    suspend fun setAdBlock(value: Boolean) {
        dataStore.edit { it[Keys.AD_BLOCK] = value }
    }

    /** 데스크톱 웹 모드로 불러오기. */
    val desktopMode: Flow<Boolean> = dataStore.data.map { it[Keys.DESKTOP_MODE] ?: false }

    suspend fun setDesktopMode(value: Boolean) {
        dataStore.edit { it[Keys.DESKTOP_MODE] = value }
    }

    /** 퀵 작업 바의 크기 배율. 1 이 기본. */
    val quickBarScale: Flow<Float> = dataStore.data.map { it[Keys.QUICK_BAR_SCALE] ?: 1f }

    suspend fun setQuickBarScale(value: Float) {
        dataStore.edit { it[Keys.QUICK_BAR_SCALE] = value }
    }

    /** 퀵 작업 바의 투명도. 0 이 불투명. */
    val quickBarTransparency: Flow<Float> = dataStore.data.map { (it[Keys.QUICK_BAR_TRANSPARENCY] ?: DEFAULT_BAR_TRANSPARENCY).coerceIn(0f, MAX_BAR_TRANSPARENCY) }

    suspend fun setQuickBarTransparency(value: Float) {
        dataStore.edit { it[Keys.QUICK_BAR_TRANSPARENCY] = value }
    }

    /** Play 에서 마지막으로 확인한 프리미엄 구매 여부. */
    val premiumPurchased: Flow<Boolean> = dataStore.data.map { it[Keys.PREMIUM_PURCHASED] ?: false }

    suspend fun setPremiumPurchased(value: Boolean) {
        dataStore.edit { it[Keys.PREMIUM_PURCHASED] = value }
    }

    /** 개발용 빌드에서 결제 없이 프리미엄을 켜 본 값. */
    val premiumTest: Flow<Boolean> = dataStore.data.map { it[Keys.PREMIUM_TEST] ?: false }

    suspend fun setPremiumTest(value: Boolean) {
        dataStore.edit { it[Keys.PREMIUM_TEST] = value }
    }

    /** 새 작업을 저장한 횟수를 하나 올리고 그 값을 돌려준다. 전면 광고 간격을 세는 데 쓴다. */
    suspend fun countNewTaskSave(): Int {
        val prefs = dataStore.edit { it[Keys.NEW_TASK_SAVES] = (it[Keys.NEW_TASK_SAVES] ?: 0) + 1 }
        return prefs[Keys.NEW_TASK_SAVES] ?: 0
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    /** 오버레이를 켠 시각(epoch millis). 꺼져 있으면 null. 홈의 실행 시간 표시에 쓴다. */
    val overlayStartedAt: Flow<Long?> = dataStore.data.map { it[Keys.OVERLAY_STARTED_AT] }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        dataStore.edit {
            val wasEnabled = it[Keys.OVERLAY_ENABLED] ?: false
            if (!enabled) {
                it.remove(Keys.OVERLAY_STARTED_AT)
            } else if (!wasEnabled || it[Keys.OVERLAY_STARTED_AT] == null) {
                it[Keys.OVERLAY_STARTED_AT] = System.currentTimeMillis()
            }
            it[Keys.OVERLAY_ENABLED] = enabled
        }
    }

    /** 앱 초기화: 구매 기록만 두고 설정을 모두 지운다. */
    suspend fun clearExceptPurchase() {
        dataStore.edit { prefs ->
            val purchased = prefs[Keys.PREMIUM_PURCHASED]
            prefs.clear()
            if (purchased != null) prefs[Keys.PREMIUM_PURCHASED] = purchased
        }
    }

    private object Keys {
        val AD_BLOCK = booleanPreferencesKey("ad_block")
        val PREMIUM_PURCHASED = booleanPreferencesKey("premium_purchased")
        val PREMIUM_TEST = booleanPreferencesKey("premium_test")
        val NEW_TASK_SAVES = intPreferencesKey("new_task_saves")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_STARTED_AT = longPreferencesKey("overlay_started_at")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val QUICK_BAR_SIDE = stringPreferencesKey("quick_bar_side")
        val QUICK_BAR_OFFSET = floatPreferencesKey("quick_bar_offset")
        val QUICK_BAR_SCALE = floatPreferencesKey("quick_bar_scale")
        val QUICK_BAR_TRANSPARENCY = floatPreferencesKey("quick_bar_transparency")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BOOT_START = booleanPreferencesKey("boot_start")
        val KEEP_MEDIA = booleanPreferencesKey("keep_media")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
    }
}

/** 퀵 바 투명도의 기본값. */
const val DEFAULT_BAR_TRANSPARENCY = 0.05f

/** 흰 화면 위에서도 퀵 바 라벨이 읽히는 가장 큰 투명도. */
const val MAX_BAR_TRANSPARENCY = 0.25f
