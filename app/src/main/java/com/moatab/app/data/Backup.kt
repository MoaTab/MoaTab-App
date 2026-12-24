package com.moatab.app.data

import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 백업 파일 내용. 기기 안의 id 는 담지 않고, 그룹은 이름으로 잇는다. */
@Serializable
data class BackupFile(
    val app: String = BACKUP_APP,
    val version: Int = BACKUP_VERSION,
    val groups: List<String> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
)

@Serializable
data class BackupTask(
    val title: String,
    val type: TaskType,
    val iconKind: IconKind = IconKind.COLOR,
    val iconColor: Int = 0,
    /** 올린 아이콘 이미지(Base64). */
    val iconImage: String? = null,
    val iconGlyph: String? = null,
    val splitTopPackage: String? = null,
    val splitTopLabel: String? = null,
    val splitBottomPackage: String? = null,
    val splitBottomLabel: String? = null,
    val splitRatio: Float? = null,
    val quickSlot: Int? = null,
    val group: String? = null,
    val webViews: List<BackupWebView> = emptyList(),
)

@Serializable
data class BackupWebView(
    val url: String,
    val display: OverlayDisplay,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val folded: Boolean = false,
    val layer: Int = 0,
)

private const val BACKUP_APP = "MoaTab"
private const val BACKUP_VERSION = 1

private val format = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun encodeBackup(file: BackupFile): String = format.encodeToString(BackupFile.serializer(), file)

/** MoaTab 백업이 아니거나 읽을 수 없으면 null. 웹 주소가 아닌 웹뷰는 버린다(파일은 누가 고쳤을 수 있다). */
fun decodeBackup(text: String): BackupFile? {
    val file = runCatching { format.decodeFromString(BackupFile.serializer(), text) }.getOrNull() ?: return null
    if (file.app != BACKUP_APP || file.version > BACKUP_VERSION) return null
    val tasks = file.tasks.mapNotNull { task ->
        val webViews = task.webViews.filter { isWebUrl(it.url) }
        task.copy(webViews = webViews).takeUnless { task.type == TaskType.WEBVIEW && webViews.isEmpty() }
    }
    return file.copy(tasks = tasks)
}

private fun isWebUrl(url: String): Boolean =
    url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
