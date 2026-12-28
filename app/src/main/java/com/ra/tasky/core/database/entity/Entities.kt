package com.ra.tasky.core.database.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "categories", indices = [Index("nameKey", unique = true)])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameKey: String,
    val color: Int,
    val icon: String
)

@Entity(
    tableName = "series",
    foreignKeys = [ForeignKey(CategoryEntity::class, ["id"], ["categoryId"])],
    indices = [Index("categoryId")]
)
data class SeriesEntity(
    @PrimaryKey val id: String,
    val anchorDate: LocalDate,
    val frequency: String,
    val intervalCount: Int,
    val weekdays: String,
    val carryPolicy: String,
    val endDate: LocalDate?,
    val categoryId: String,
    val title: String,
    val notes: String,
    val priority: String,
    val scheduledMinute: Int?,
    val dueDays: Long?,
    val dueMinute: Int?,
    val template: String,
    val stoppedBefore: LocalDate? = null,
    val trashBatch: String? = null
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(CategoryEntity::class, ["id"], ["categoryId"]),
        ForeignKey(SeriesEntity::class, ["id"], ["seriesId"])
    ],
    indices = [
        Index("categoryId"), Index("seriesId", "originDate", unique = true),
        Index("scheduledDate"), Index("dueDate"), Index("completedLocalDate"), Index("deletedAt")
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val categoryId: String,
    val priority: String,
    val scheduledDate: LocalDate?,
    val scheduledMinute: Int?,
    val dueDate: LocalDate?,
    val dueMinute: Int?,
    val seriesId: String?,
    val originDate: LocalDate?,
    val completedAt: Long?,
    val completedLocalDate: LocalDate?,
    val missedAt: Long?,
    val deletedAt: Long?,
    val revision: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val trashBatch: String? = null
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [ForeignKey(TaskEntity::class, ["id"], ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId", "sortOrder")]
)
data class ChecklistEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val done: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "reminders",
    foreignKeys = [ForeignKey(TaskEntity::class, ["id"], ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId"), Index("nextFireAt")]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val offsetMinutes: Int?,
    val customDate: LocalDate?,
    val customMinute: Int?,
    val snoozedUntilAt: Long?,
    val deliveredForAt: Long?,
    val revision: Long,
    val nextFireAt: Long?
)

@Entity(
    tableName = "series_exceptions",
    primaryKeys = ["seriesId", "originDate"],
    foreignKeys = [ForeignKey(SeriesEntity::class, ["id"], ["seriesId"], onDelete = ForeignKey.CASCADE)]
)
data class ExceptionEntity(val seriesId: String, val originDate: LocalDate)
