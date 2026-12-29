package com.moatab.app.data.local

import androidx.room.Update
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAt ASC, id ASC")
    abstract fun observeAll(): Flow<List<TaskWithWebViews>>

    @Query("SELECT * FROM task_groups ORDER BY position ASC, id ASC")
    abstract fun observeGroups(): Flow<List<TaskGroupEntity>>

    @Insert
    protected abstract suspend fun insertTask(task: TaskEntity): Long

    @Insert
    protected abstract suspend fun insertWebViews(webViews: List<TaskWebViewEntity>)

    @Insert
    abstract suspend fun insertGroup(group: TaskGroupEntity): Long

    /** 작업과 웹뷰 URL들을 한 번에 저장한다. 만들어진 작업 id 를 돌려준다. */
    @Transaction
    open suspend fun insert(task: TaskEntity, webViews: List<TaskWebViewEntity>): Long {
        val id = insertTask(task)
        if (webViews.isNotEmpty()) insertWebViews(webViews.map { it.copy(taskId = id) })
        return id
    }

    @Update
    protected abstract suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM task_webviews WHERE taskId = :taskId AND id NOT IN (:keep)")
    protected abstract suspend fun deleteWebViewsExcept(taskId: Long, keep: List<Long>)

    @Upsert
    protected abstract suspend fun upsertWebViews(webViews: List<TaskWebViewEntity>)

    /**
     * 고친 작업을 덮어쓴다. 남은 웹뷰는 id 를 그대로 두고, 빠진 것은 지운다.
     * 떠 있는 창이 id 로 위치를 저장하므로 id 가 바뀌면 안 된다.
     */
    @Transaction
    open suspend fun update(task: TaskEntity, webViews: List<TaskWebViewEntity>) {
        updateTask(task)
        deleteWebViewsExcept(task.id, webViews.map { it.id }.filter { it != 0L })
        if (webViews.isNotEmpty()) upsertWebViews(webViews.map { it.copy(taskId = task.id) })
    }

    /** 퀵 작업 슬롯 번호를 정하거나(null 이면 해제) 바꾼다. */
    @Query("UPDATE task_webviews SET x = :x, y = :y WHERE id = :webViewId")
    abstract suspend fun setWebViewPosition(webViewId: Long, x: Float, y: Float)

    @Query("UPDATE tasks SET quickSlot = :slot WHERE id = :taskId")
    abstract suspend fun setQuickSlot(taskId: Long, slot: Int?)

    /** 작업을 그룹에 넣는다(null 이면 미분류). */
    @Query("UPDATE tasks SET groupId = :groupId WHERE id = :taskId")
    abstract suspend fun setGroup(taskId: Long, groupId: Long?)

    @Query("UPDATE task_groups SET collapsed = :collapsed WHERE id = :groupId")
    abstract suspend fun setGroupCollapsed(groupId: Long, collapsed: Boolean)

    @Query("UPDATE task_groups SET name = :name WHERE id = :groupId")
    abstract suspend fun renameGroup(groupId: Long, name: String)

    /** 그룹을 지운다. 그 그룹의 작업은 미분류로 돌아간다. */
    @Query("DELETE FROM task_groups WHERE id = :groupId")
    abstract suspend fun deleteGroup(groupId: Long)

    @Delete
    abstract suspend fun delete(task: TaskEntity)
}
