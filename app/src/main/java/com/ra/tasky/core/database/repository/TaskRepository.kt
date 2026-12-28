package com.ra.tasky.core.database.repository

import androidx.room3.withWriteTransaction
import com.ra.tasky.core.database.TaskyDatabase
import com.ra.tasky.core.database.data.TaskDao

class TaskRepository(private val db: TaskyDatabase) {
    private val dao = db.tasks()
    val rows = dao.observeTasks()
    val categories = dao.observeCategories()

    suspend fun snapshot() = dao.tasks()
    suspend fun categories() = dao.categories()
    suspend fun <T> write(block: suspend TaskDao.() -> T): T =
        db.withWriteTransaction { dao.block() }
}
