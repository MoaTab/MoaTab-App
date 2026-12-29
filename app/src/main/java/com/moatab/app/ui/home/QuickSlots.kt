package com.moatab.app.ui.home

/** 무료에서 퀵 작업에 등록할 수 있는 최대 개수. 프리미엄은 제한이 없다. */
const val QUICK_MAX = 3

/** 퀵 작업이 [count] 개일 때 더 넣을 수 있는지. */
fun canAddQuick(count: Int, premium: Boolean): Boolean = premium || count < QUICK_MAX

/** 쓰고 있는 슬롯 번호들 다음에 올 새 번호. 비어 있으면 0. */
fun nextQuickSlot(used: List<Int>): Int = (used.maxOrNull() ?: -1) + 1
