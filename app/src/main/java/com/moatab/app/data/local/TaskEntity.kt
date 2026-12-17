package com.moatab.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 사용자가 등록한 작업.
 *
 * - [TaskType.WEBVIEW]: URL마다 오버레이 창을 띄움. URL은 [TaskWebViewEntity] 에 저장.
 * - [TaskType.SPLIT]: 타사 앱 2개를 위/아래 화면 분할로 실행. 앱 정보와 비율은 이 행의 split* 필드.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: TaskType,
    val iconKind: IconKind = IconKind.COLOR,
    /** 작업 아이콘 색 팔레트 번호(0..6). [IconKind.COLOR] 일 때 배경색. */
    val iconColor: Int = 0,
    /** 앱 내부 저장소에 복사해 둔 이미지 파일 이름. 원본 경로는 저장하지 않는다. */
    val iconImageFile: String? = null,
    val splitTopPackage: String? = null,
    val splitTopLabel: String? = null,
    val splitBottomPackage: String? = null,
    val splitBottomLabel: String? = null,
    /** 위쪽 앱이 차지하는 비율(0..1). */
    val splitRatio: Float? = null,
    /** 퀵 작업 슬롯 번호. null 이면 퀵 작업이 아니다. */
    val quickSlot: Int? = null,
    val createdAt: Long,
)

enum class TaskType { WEBVIEW, SPLIT }

enum class IconKind { FAVICON, IMAGE, COLOR }
