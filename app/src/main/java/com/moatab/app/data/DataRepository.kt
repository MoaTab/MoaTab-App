package com.moatab.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebStorage
import com.moatab.app.billing.FREE_TASK_LIMIT
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.MoaTabDatabase
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.settings.SettingsRepository
import com.moatab.app.icon.TaskIconFiles
import com.moatab.app.ui.home.QUICK_MAX
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** 가져온 결과. [skipped] 는 무료 한도 때문에 넣지 못한 작업 수. */
data class ImportResult(val added: Int, val skipped: Int)

/** 저장한 데이터 전체를 다루는 일: 파일로 내보내기·가져오기, 초기화. */
@Singleton
class DataRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tasks: TaskRepository,
    private val settings: SettingsRepository,
    private val database: MoaTabDatabase,
) {
    /** 내보낸 작업 수. */
    suspend fun export(target: Uri): Int = withContext(Dispatchers.IO) {
        val groups = tasks.observeGroups().first()
        val names = groups.associate { it.id to it.name }
        val items = tasks.observeTasks().first().map { item ->
            val task = item.task
            val image = task.iconImageFile?.let { TaskIconFiles.file(context, it) }?.takeIf { it.isFile }
            BackupTask(
                title = task.title,
                type = task.type,
                iconKind = task.iconKind,
                iconColor = task.iconColor,
                iconImage = image?.let { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) },
                iconGlyph = task.iconGlyph,
                splitTopPackage = task.splitTopPackage,
                splitTopLabel = task.splitTopLabel,
                splitBottomPackage = task.splitBottomPackage,
                splitBottomLabel = task.splitBottomLabel,
                splitRatio = task.splitRatio,
                quickSlot = task.quickSlot,
                group = names[task.groupId],
                webViews = item.webViews.sortedBy { it.position }.map {
                    BackupWebView(it.url, it.display, it.x, it.y, it.width, it.height, it.folded, it.layer)
                },
            )
        }
        val text = encodeBackup(BackupFile(groups = groups.map { it.name }, tasks = items))
        checkNotNull(context.contentResolver.openOutputStream(target, "wt")).use { it.write(text.toByteArray()) }
        items.size
    }

    /** 있는 작업은 두고 파일의 작업을 더한다. MoaTab 백업이 아니면 null. */
    suspend fun import(source: Uri, premium: Boolean): ImportResult? = withContext(Dispatchers.IO) {
        val text = checkNotNull(context.contentResolver.openInputStream(source)).use { it.readBytes().decodeToString() }
        val backup = decodeBackup(text) ?: return@withContext null
        val existing = tasks.observeTasks().first()
        val room = if (premium) backup.tasks.size else (FREE_TASK_LIMIT - existing.size).coerceAtLeast(0)
        val accepted = backup.tasks.take(room)
        val current = tasks.observeGroups().first()
        val groupIds = current.associate { it.name to it.id }.toMutableMap()
        var position = nextGroupPosition(current)
        for (name in backup.groups) {
            if (name !in groupIds) groupIds[name] = tasks.addGroup(name, position++)
        }
        val slots = existing.mapNotNull { it.task.quickSlot }.toMutableSet()
        val now = System.currentTimeMillis()
        accepted.forEachIndexed { index, item ->
            val slot = item.quickSlot?.let { wanted ->
                val free = if (wanted in slots) generateSequence(0) { it + 1 }.first { it !in slots } else wanted
                free.takeIf { premium || slots.size < QUICK_MAX }
            }
            if (slot != null) slots += slot
            val image = item.iconImage?.let { saveIcon(it) }
            val entity = TaskEntity(
                title = item.title,
                type = item.type,
                iconKind = if (item.iconKind == IconKind.IMAGE && image == null) IconKind.COLOR else item.iconKind,
                iconColor = item.iconColor,
                iconImageFile = image,
                iconGlyph = item.iconGlyph,
                splitTopPackage = item.splitTopPackage,
                splitTopLabel = item.splitTopLabel,
                splitBottomPackage = item.splitBottomPackage,
                splitBottomLabel = item.splitBottomLabel,
                splitRatio = item.splitRatio,
                quickSlot = slot,
                groupId = item.group?.let { groupIds[it] },
                createdAt = now + index,
            )
            val webViews = item.webViews.mapIndexed { order, web ->
                TaskWebViewEntity(
                    taskId = 0,
                    url = web.url,
                    display = web.display,
                    x = web.x,
                    y = web.y,
                    width = web.width,
                    height = web.height,
                    position = order,
                    folded = web.folded,
                    layer = web.layer,
                )
            }
            tasks.save(entity, webViews)
        }
        ImportResult(accepted.size, backup.tasks.size - accepted.size)
    }

    /** 파일 이름은 새로 짓는다. 백업에 적힌 이름은 쓰지 않는다. */
    private fun saveIcon(base64: String): String? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val name = "${UUID.randomUUID()}.png"
        val file = TaskIconFiles.file(context, name)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        name
    }.getOrNull()

    /** 작업·그룹·아이콘·웹 데이터·설정을 모두 지운다. 구매 기록은 남긴다. */
    suspend fun wipe() {
        withContext(Dispatchers.IO) {
            database.clearAllTables()
            TaskIconFiles.file(context, "x").parentFile?.deleteRecursively()
            settings.clearExceptPurchase()
        }
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }
}
