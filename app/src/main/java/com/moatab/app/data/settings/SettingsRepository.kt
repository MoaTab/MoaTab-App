package com.moatab.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

    private object Keys {
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_STARTED_AT = longPreferencesKey("overlay_started_at")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val QUICK_BAR_SIDE = stringPreferencesKey("quick_bar_side")
    }
}
