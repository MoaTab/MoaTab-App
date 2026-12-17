package com.moatab.app.ui.tasks

import com.moatab.app.data.local.TaskType

/** 작업 목록 상단 필터. */
enum class TaskFilter {
    ALL, WEBVIEW, SPLIT;

    fun matches(type: TaskType): Boolean = when (this) {
        ALL -> true
        WEBVIEW -> type == TaskType.WEBVIEW
        SPLIT -> type == TaskType.SPLIT
    }
}
