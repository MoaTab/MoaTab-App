package com.moatab.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 하단 탭(홈·작업 목록·설정)을 가진 메인 화면. 탭 전환은 MainScreen 안에서 처리한다. */
@Serializable
data object Main : NavKey

/** 첫 실행 온보딩(소개 슬라이드 → 권한 → 제조사별 주의사항). */
@Serializable
data object Onboarding : NavKey

/** 작업 만들기 마법사. */
@Serializable
data object TaskCreate : NavKey

/** 저장한 작업 고치기: 만들기 마법사를 그 작업의 값으로 연다. */
@Serializable
data class TaskEdit(val taskId: Long) : NavKey

/** 오픈소스 라이선스 목록. */
@Serializable
data object Licenses : NavKey

/** 프리미엄 안내와 구매. */
@Serializable
data object Premium : NavKey
