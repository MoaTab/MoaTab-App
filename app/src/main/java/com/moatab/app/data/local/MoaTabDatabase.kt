package com.moatab.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [TaskEntity::class], version = 1, exportSchema = true)
abstract class MoaTabDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
