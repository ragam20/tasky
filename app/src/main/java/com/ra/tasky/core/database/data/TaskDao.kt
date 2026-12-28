package com.ra.tasky.core.database.data

import androidx.room3.*
import com.ra.tasky.core.database.entity.*
import kotlinx.coroutines.flow.Flow

data class TaskRow(
    @Embedded val task: TaskEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["taskId"]) val steps: List<ChecklistEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["taskId"]) val reminders: List<ReminderEntity>,
    @Relation(parentColumns = ["seriesId"], entityColumns = ["id"]) val series: SeriesEntity?
)

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCategory(value: CategoryEntity): Long

    @Query("SELECT * FROM categories ORDER BY rowid")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY rowid")
    suspend fun categories(): List<CategoryEntity>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAt, rowid")
    fun observeTasks(): Flow<List<TaskRow>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAt, rowid")
    suspend fun tasks(): List<TaskRow>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun task(id: String): TaskRow?

    @Transaction
    @Query("SELECT * FROM tasks WHERE seriesId = :id ORDER BY originDate")
    suspend fun occurrences(id: String): List<TaskRow>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id IN (SELECT taskId FROM reminders WHERE deliveredForAt IS NULL)")
    suspend fun withPendingReminders(): List<TaskRow>

    @Query("SELECT * FROM tasks WHERE deletedAt <= :cutoff")
    suspend fun expired(cutoff: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE trashBatch = :batch")
    suspend fun batch(batch: String): List<TaskEntity>

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Upsert suspend fun save(task: TaskEntity)
    @Upsert suspend fun save(series: SeriesEntity)
    @Upsert suspend fun save(exception: ExceptionEntity)
    @Upsert suspend fun save(reminder: ReminderEntity)
    @Insert suspend fun insertSteps(steps: List<ChecklistEntity>)
    @Insert suspend fun insertReminders(reminders: List<ReminderEntity>)

    @Query("DELETE FROM checklist_items WHERE taskId = :id")
    suspend fun clearSteps(id: String)

    @Query("DELETE FROM reminders WHERE taskId = :id")
    suspend fun clearReminders(id: String)

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun reminder(id: String): ReminderEntity?

    @Query("SELECT * FROM series")
    suspend fun series(): List<SeriesEntity>

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun series(id: String): SeriesEntity?

    @Query("SELECT * FROM series_exceptions WHERE seriesId = :id")
    suspend fun exceptions(id: String): List<ExceptionEntity>

    @Query("DELETE FROM series WHERE stoppedBefore IS NOT NULL AND NOT EXISTS (SELECT 1 FROM tasks WHERE tasks.seriesId = series.id)")
    suspend fun clearUnusedSeries()
}
