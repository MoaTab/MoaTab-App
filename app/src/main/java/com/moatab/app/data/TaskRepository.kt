package com.moatab.app.data

import com.moatab.app.data.local.TaskDao
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val dao: TaskDao,
) {
    fun observeTasks(): Flow<List<TaskWithWebViews>> = dao.observeAll()

    suspend fun save(task: TaskEntity, webViews: List<TaskWebViewEntity> = emptyList()): Long =
        dao.insert(task, webViews)

    suspend fun setQuickSlot(taskId: Long, slot: Int?) = dao.setQuickSlot(taskId, slot)

    suspend fun updateNameAndColor(taskId: Long, title: String, iconColor: Int) =
        dao.updateNameAndColor(taskId, title, iconColor)

    suspend fun delete(task: TaskEntity) = dao.delete(task)
}
