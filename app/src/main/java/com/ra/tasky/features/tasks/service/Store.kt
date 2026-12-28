package com.ra.tasky.features.tasks.service

import com.ra.tasky.core.database.data.TaskDao
import com.ra.tasky.core.database.data.TaskRow
import com.ra.tasky.core.database.entity.ChecklistEntity
import com.ra.tasky.features.tasks.alarm
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.tasks.toEntity

/** Replace the event and its children inside the caller's write transaction. */
internal suspend fun TaskDao.store(value: Task, old: TaskRow? = null, batch: String? = null) {
    val now = System.currentTimeMillis()
    val task = value.copy(revision = (old?.task?.revision ?: 0) + 1)
    save(task.toEntity(old?.task?.createdAt ?: now, now, batch))
    if (old?.steps?.isNotEmpty() == true) clearSteps(task.id)
    if (old?.reminders?.isNotEmpty() == true) clearReminders(task.id)
    if (task.steps.isNotEmpty()) insertSteps(task.steps.mapIndexed { index, step ->
        ChecklistEntity(step.id, task.id, step.title.trim(), step.done, index)
    })
    if (task.reminders.isNotEmpty()) insertReminders(task.reminders.map {
        task.alarm(it.copy(revision = task.revision))
    })
}
