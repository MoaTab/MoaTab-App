package com.moatab.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Navigation 3 화면 키. 화면이 늘어나면 여기에 추가. */
@Serializable
data object Home : NavKey

/** 첫 실행 온보딩(소개 슬라이드 → 권한 → 제조사별 주의사항). */
@Serializable
data object Onboarding : NavKey
