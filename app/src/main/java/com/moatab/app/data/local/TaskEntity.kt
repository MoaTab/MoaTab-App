package com.moatab.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 사용자가 등록한 작업.
 * 세부 필드(앱 패키지, 웹뷰 URL 최대 3개, 화면 비율 배치, 아이콘 등)는
 * 작업 등록 화면을 구현할 때 명세에 맞춰 확장한다.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: TaskType,
    val createdAt: Long,
)

enum class TaskType { APP, WEBVIEW, SPLIT }
