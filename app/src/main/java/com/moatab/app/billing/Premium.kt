package com.moatab.app.billing

/** Play Console 에 등록할 한 번 구매 상품의 ID. */
const val PREMIUM_PRODUCT_ID = "premium_lifetime"

/** 무료로 등록할 수 있는 작업 수. */
const val FREE_TASK_LIMIT = 5

/** 작업이 [count] 개 있을 때 새로 더 만들 수 있는지. 이미 넘긴 작업은 그대로 두고 새 등록만 막는다. */
fun canAddTask(count: Int, premium: Boolean): Boolean = premium || count < FREE_TASK_LIMIT
