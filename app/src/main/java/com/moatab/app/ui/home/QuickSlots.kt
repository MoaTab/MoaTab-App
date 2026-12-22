package com.moatab.app.ui.home

/** 쓰고 있는 슬롯 번호들 다음에 올 새 번호. 비어 있으면 0. */
fun nextQuickSlot(used: List<Int>): Int = (used.maxOrNull() ?: -1) + 1
