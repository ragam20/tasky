package com.ra.tasky.core.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.ra.tasky.core.database.converter.Dates
import com.ra.tasky.core.database.data.TaskDao
import com.ra.tasky.core.database.entity.*

@Database(
    entities = [CategoryEntity::class, TaskEntity::class, ChecklistEntity::class,
        ReminderEntity::class, SeriesEntity::class, ExceptionEntity::class],
    version = 1
)
@ColumnTypeConverters(Dates::class)
abstract class TaskyDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
}
