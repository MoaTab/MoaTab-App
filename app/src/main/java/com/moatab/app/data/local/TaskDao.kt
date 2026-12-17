package com.moatab.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC, id DESC")
    abstract fun observeAll(): Flow<List<TaskWithWebViews>>

    @Insert
    protected abstract suspend fun insertTask(task: TaskEntity): Long

    @Insert
    protected abstract suspend fun insertWebViews(webViews: List<TaskWebViewEntity>)

    /** 작업과 웹뷰 URL들을 한 번에 저장한다. 만들어진 작업 id 를 돌려준다. */
    @Transaction
    open suspend fun insert(task: TaskEntity, webViews: List<TaskWebViewEntity>): Long {
        val id = insertTask(task)
        if (webViews.isNotEmpty()) insertWebViews(webViews.map { it.copy(taskId = id) })
        return id
    }

    /** 퀵 작업 슬롯 번호를 정하거나(null 이면 해제) 바꾼다. */
    @Query("UPDATE tasks SET quickSlot = :slot WHERE id = :taskId")
    abstract suspend fun setQuickSlot(taskId: Long, slot: Int?)

    /** 이름과 아이콘 색을 바꾼다. */
    @Query("UPDATE tasks SET title = :title, iconColor = :iconColor WHERE id = :taskId")
    abstract suspend fun updateNameAndColor(taskId: Long, title: String, iconColor: Int)

    @Delete
    abstract suspend fun delete(task: TaskEntity)
}
