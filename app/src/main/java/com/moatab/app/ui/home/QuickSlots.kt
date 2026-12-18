package com.moatab.app.ui.home


/**
 * 퀵 작업 최대 개수. 명세에 아직 정해지지 않아 디자인의 퀵 작업 칸(3/4)에 맞춰 4개.
 * 정해지면 이 값만 바꾸면 된다.
 */
const val QUICK_MAX = 4

/** 쓰고 있는 슬롯 번호들 다음에 올 새 번호. 비어 있으면 0. */
fun nextQuickSlot(used: List<Int>): Int = (used.maxOrNull() ?: -1) + 1
