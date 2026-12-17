package com.moatab.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class TaskWithWebViews(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val webViews: List<TaskWebViewEntity>,
)
