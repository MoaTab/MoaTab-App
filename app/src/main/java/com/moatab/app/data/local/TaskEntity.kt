package com.moatab.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 사용자가 등록한 작업.
 *
 * - [TaskType.WEBVIEW]: URL마다 오버레이 창을 띄움. URL은 [TaskWebViewEntity] 에 저장.
 * - [TaskType.SPLIT]: 타사 앱 2개를 위/아래 화면 분할로 실행. 앱 정보와 비율은 이 행의 split* 필드.
 */
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("groupId")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: TaskType,
    val iconKind: IconKind = IconKind.COLOR,
    /** 작업 아이콘 색 팔레트 번호(0..6). 글자·그림 아이콘의 배경색. */
    val iconColor: Int = 0,
    /** 앱 내부 저장소에 복사해 둔 이미지 파일 이름. 원본 경로는 저장하지 않는다. */
    val iconImageFile: String? = null,
    /** [IconKind.GLYPH] 일 때 고른 그림 이름([TaskGlyph.key]). */
    val iconGlyph: String? = null,
    val splitTopPackage: String? = null,
    val splitTopLabel: String? = null,
    val splitBottomPackage: String? = null,
    val splitBottomLabel: String? = null,
    /** 위쪽 앱이 차지하는 비율(0..1). */
    val splitRatio: Float? = null,
    /** 퀵 작업 슬롯 번호. null 이면 퀵 작업이 아니다. */
    val quickSlot: Int? = null,
    /** 속한 그룹. null 이면 미분류. */
    val groupId: Long? = null,
    val createdAt: Long,
)

enum class TaskType { WEBVIEW, SPLIT }

/** COLOR: 색 위에 이름 첫 글자, IMAGE: 올린 이미지, GLYPH: 고른 그림, FAVICON: (아직 없음). */
enum class IconKind { FAVICON, IMAGE, COLOR, GLYPH }
