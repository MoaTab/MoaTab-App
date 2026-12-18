package com.moatab.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 작업 목록의 그룹(폴더). 작업은 그룹에 속하거나, 속하지 않으면 '미분류'에 보인다. */
@Entity(tableName = "task_groups")
data class TaskGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** 목록에서 보이는 순서(작을수록 위). */
    val position: Int,
    /** 접혀 있는지. 접힌 상태는 다시 열 때까지 유지한다. */
    val collapsed: Boolean = false,
)
