package com.moatab.app.ui.home

/** 홈 퀵 작업 레일 한 페이지에 보이는 개수. */
const val QUICK_PAGE_SIZE = 3

/**
 * 퀵 작업 최대 개수. 명세에 아직 정해지지 않아 두 페이지(6개)로 잡았다.
 * 정해지면 이 값만 바꾸면 된다.
 */
const val QUICK_MAX = 6

/** 쓰고 있는 슬롯 번호들 다음에 올 새 번호. 비어 있으면 0. */
fun nextQuickSlot(used: List<Int>): Int = (used.maxOrNull() ?: -1) + 1
