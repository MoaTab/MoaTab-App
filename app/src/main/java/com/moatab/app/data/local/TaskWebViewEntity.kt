package com.moatab.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 웹뷰 작업의 URL 하나 = 오버레이 창 하나. 작업당 최대 2개. */
@Entity(
    tableName = "task_webviews",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class TaskWebViewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val url: String,
    val display: OverlayDisplay,
    /** 위치·크기는 화면 비율(0..1)로 저장한다. 기기·회전이 바뀌어도 같은 배치가 된다. */
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    /** 작업 안에서의 순서. */
    val position: Int,
    /** 만들 때 숨겨 둔 창인지. 실행하면 숨은 채로(팝업은 아이콘으로) 열린다. */
    @ColumnInfo(defaultValue = "0")
    val folded: Boolean = false,
    /** 창끼리 겹칠 때의 앞뒤. 클수록 앞이고, 같으면 [position] 이 뒤인 창이 앞이다. */
    @ColumnInfo(defaultValue = "0")
    val layer: Int = 0,
)

/** 오버레이 표시 형태. */
enum class OverlayDisplay { BOTTOM_SHEET, DRAWER, POPUP }
