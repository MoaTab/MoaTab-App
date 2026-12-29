package com.moatab.app.data

import com.moatab.app.data.local.TaskDao
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGroupEntity
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** 새 그룹이 맨 아래에 오는 순서값. 지운 그룹 때문에 번호가 비어 있을 수 있어 개수로 세지 않는다. */
fun nextGroupPosition(groups: List<TaskGroupEntity>): Int = (groups.maxOfOrNull { it.position } ?: -1) + 1

@Singleton
class TaskRepository @Inject constructor(
    private val dao: TaskDao,
) {
    fun observeTasks(): Flow<List<TaskWithWebViews>> = dao.observeAll()

    fun observeGroups(): Flow<List<TaskGroupEntity>> = dao.observeGroups()

    suspend fun save(task: TaskEntity, webViews: List<TaskWebViewEntity> = emptyList()): Long =
        dao.insert(task, webViews)

    suspend fun setWebViewPosition(webViewId: Long, x: Float, y: Float) = dao.setWebViewPosition(webViewId, x, y)

    suspend fun setQuickSlot(taskId: Long, slot: Int?) = dao.setQuickSlot(taskId, slot)

    suspend fun update(task: TaskEntity, webViews: List<TaskWebViewEntity>) = dao.update(task, webViews)

    suspend fun setGroup(taskId: Long, groupId: Long?) = dao.setGroup(taskId, groupId)

    /** 새 그룹을 맨 아래에 만든다. */
    suspend fun addGroup(name: String, position: Int): Long =
        dao.insertGroup(TaskGroupEntity(name = name, position = position))

    suspend fun renameGroup(groupId: Long, name: String) = dao.renameGroup(groupId, name)

    suspend fun setGroupCollapsed(groupId: Long, collapsed: Boolean) = dao.setGroupCollapsed(groupId, collapsed)

    suspend fun deleteGroup(groupId: Long) = dao.deleteGroup(groupId)

    suspend fun delete(task: TaskEntity) = dao.delete(task)
}
