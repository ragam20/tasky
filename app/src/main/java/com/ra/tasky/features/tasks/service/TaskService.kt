package com.ra.tasky.features.tasks.service

import com.ra.tasky.common.utils.fireAt
import com.ra.tasky.core.database.data.TaskDao
import com.ra.tasky.core.database.data.TaskRow
import com.ra.tasky.core.database.entity.ExceptionEntity
import com.ra.tasky.core.database.entity.TaskEntity
import com.ra.tasky.core.database.repository.TaskRepository
import com.ra.tasky.features.tasks.*
import com.ra.tasky.features.tasks.model.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.map

const val TRASH_TTL = 30L * 24 * 60 * 60 * 1000

class TaskService(
    private val repository: TaskRepository,
    private val afterCommit: suspend () -> Unit
) {
    val tasks = repository.rows.map { rows -> rows.map(TaskRow::toTask) }
    val categoryList = repository.categories.map { rows -> rows.map { it.toCategory() } }

    suspend fun snapshot() = repository.snapshot().map(TaskRow::toTask)
    suspend fun categories() = repository.categories().map { it.toCategory() }

    private suspend fun change(block: suspend TaskDao.() -> Change): Change {
        val result = repository.write(block)
        if (result == Change.Saved) afterCommit()
        return result
    }

    private fun Task.valid(): Boolean {
        if (title.isBlank() || steps.any { it.title.isBlank() }) return false
        if (scheduledMinute != null && (scheduled == null || scheduledMinute !in 0..1439)) return false
        if (dueMinute != null && (due == null || dueMinute !in 0..1439)) return false
        if (scheduled != null && due != null && (scheduled > due ||
                (scheduled == due && (scheduledMinute ?: 0) > (dueMinute ?: 1439)))) return false
        if (rule != null && (scheduled == null || rule.interval < 1 ||
                rule.weekdays.any { it !in 1..7 } || (rule.end != null && rule.end < scheduled))) return false
        return reminders.all {
            if (it.offset != null) it.offset >= 0 && it.custom == null && dueMinute != null
            else it.custom != null
        }
    }

    suspend fun save(draft: Task, future: Boolean, consent: Map<String, Long>? = null): Change = change {
        if (!draft.valid() || categories().none { it.id == draft.categoryId }) return@change Change.Invalid
        val row = task(draft.id)
        val old = row?.toTask()
        if ((old == null && draft.revision != 0L) || old?.deletedAt != null) return@change Change.Missing
        if (old != null && draft.revision != old.revision) return@change Change.Stale(old)
        val previous = old?.reminders.orEmpty().associateBy { it.id }
        var value = draft.copy(reminders = draft.reminders.map { spec ->
            val before = previous[spec.id]
            if (before != null && before.offset == spec.offset && before.custom == spec.custom &&
                (spec.custom != null || (old?.due == draft.due && old?.dueMinute == draft.dueMinute))) before
            else spec.copy(deliveredFor = null, snoozedUntil = null)
        })
        if (value.steps.isNotEmpty()) value = value.withCompletion(value.steps.all { it.done })
        if (old?.completed == true && !value.completed) {
            protectSuccessors(old, consent)?.let { return@change it }
        }
        if (old?.seriesId != null && future) {
            // Split at the original slot. An edited successor is user data, not a generated preview.
            val series = requireNotNull(row.series)
            save(series.copy(stoppedBefore = old.origin))
            for (other in occurrences(series.id)) {
                val t = other.toTask()
                if (t.origin!! <= old.origin!! || t.deletedAt != null) continue
                if (t.active && t.revision == 1L) delete(t.id)
                else store(t.standalone(), other)
            }
            value = value.copy(seriesId = null, origin = null)
        } else if (old?.seriesId != null) {
            value = value.copy(seriesId = old.seriesId, origin = old.origin, rule = old.rule)
        }
        if (value.rule != null && value.seriesId == null) {
            val series = value.asSeries(newId())
            save(series)
            value = value.copy(seriesId = series.id, origin = series.anchorDate)
        }
        store(value, row)
        clearUnusedSeries()
        value.seriesId?.let { series(it)?.let { pattern -> rollForward(pattern) } }
        Change.Saved
    }

    private fun Task.standalone() = copy(seriesId = null, origin = null, rule = null)

    private fun Task.withCompletion(done: Boolean): Task {
        if (completed == done) return this
        val instant = if (done) Instant.now() else null
        return copy(
            completedAt = instant?.toEpochMilli(),
            completedDate = instant?.atZone(ZoneId.systemDefault())?.toLocalDate(),
            missedAt = null
        )
    }

    // Confirmation is tied to both the predecessor and the exact successors the user reviewed.
    private suspend fun TaskDao.protectSuccessors(task: Task, consent: Map<String, Long>?): Change? {
        if (task.rule?.policy != Policy.WAIT || task.seriesId == null) return null
        val later = occurrences(task.seriesId).filter {
            it.task.originDate!! > task.origin!! && it.task.deletedAt == null
        }
        val changed = later.filter { it.task.revision > 1L }.associate { it.task.id to it.task.revision }
        if (changed.isNotEmpty() && changed != consent) return Change.Successor(task, changed)
        for (row in later) {
            val next = row.toTask()
            if (next.id in changed) {
                save(ExceptionEntity(task.seriesId, next.origin!!))
                store(next.standalone(), row)
            } else delete(next.id)
        }
        return null
    }

    suspend fun setCompleted(
        taskId: String, completed: Boolean, revision: Long, stepId: String? = null,
        confirmed: Boolean = false, reopen: Set<String> = emptySet(),
        consent: Map<String, Long>? = null
    ): Change = change {
        val row = task(taskId) ?: return@change Change.Missing
        val current = row.toTask()
        if (current.deletedAt != null) return@change Change.Missing
        val steps = current.steps
        val step = steps.find { it.id == stepId }
        if (stepId != null && step == null) return@change Change.Stale(current)
        if ((step?.done ?: current.completed) == completed) return@change Change.NoChange
        if (current.revision != revision) return@change Change.Stale(current)
        val updated = when {
            step != null -> steps.map { if (it.id == stepId) it.copy(done = completed) else it }
            steps.isEmpty() -> steps
            completed -> {
                if (!confirmed && steps.any { !it.done }) return@change Change.Confirm(current)
                steps.map { it.copy(done = true) }
            }
            else -> {
                if (steps.none { it.id in reopen }) return@change Change.Confirm(current)
                steps.map { if (it.id in reopen) it.copy(done = false) else it }
            }
        }
        val done = if (updated.isEmpty()) completed else updated.all { it.done }
        if (current.completed && !done) {
            protectSuccessors(current, consent)?.let { return@change it }
        }
        store(current.copy(steps = updated).withCompletion(done), row)
        row.series?.let { rollForward(it) }
        Change.Saved
    }

    suspend fun complete(taskId: String, completed: Boolean, revision: Long): Boolean =
        when (setCompleted(taskId, completed, revision)) {
            Change.Saved, Change.NoChange -> true
            else -> false
        }

    suspend fun trash(target: Task, future: Boolean): Change = change {
        val row = task(target.id) ?: return@change Change.Missing
        val current = row.toTask()
        if (current.deletedAt != null) return@change Change.NoChange
        if (current.revision != target.revision) return@change Change.Stale(current)
        val now = System.currentTimeMillis()
        val series = row.series
        if (future && series != null) {
            val batch = newId()
            save(series.copy(stoppedBefore = current.origin, trashBatch = batch))
            for (other in occurrences(series.id)) {
                val t = other.toTask()
                if (t.deletedAt == null && (t.id == current.id || t.origin!! > current.origin!! && t.active)) {
                    store(t.copy(deletedAt = now), other, batch)
                }
            }
        } else {
            store(current.copy(deletedAt = now), row)
            if (series != null) rollForward(series)
        }
        Change.Saved
    }

    suspend fun restore(target: Task): Change = change {
        val entity = task(target.id)?.task ?: return@change Change.Missing
        val deletedAt = entity.deletedAt ?: return@change Change.NoChange
        if (deletedAt <= System.currentTimeMillis() - TRASH_TTL) return@change Change.Missing
        val batchId = entity.trashBatch
        val group = if (batchId != null) batch(batchId) else listOf(entity)
        for (member in group) {
            val row = task(member.id) ?: continue
            val value = row.toTask()
            if (value.rule?.policy == Policy.WAIT && !value.completed) {
                val seriesId = requireNotNull(value.seriesId)
                val waiting = occurrences(seriesId).any {
                    it.task.originDate!! < value.origin!! && it.toTask().active
                }
                if (waiting || protectSuccessors(value, null) != null) {
                    // Keep existing work when the series already has an edited or earlier open task.
                    save(ExceptionEntity(seriesId, value.origin!!))
                    store(value.standalone().copy(deletedAt = null), row)
                    continue
                }
            }
            store(value.copy(deletedAt = null), row)
        }
        entity.seriesId?.let { id ->
            val pattern = series(id) ?: return@let
            if (batchId != null && batchId == pattern.trashBatch) save(pattern.copy(stoppedBefore = null, trashBatch = null))
        }
        Change.Saved
    }

    private suspend fun TaskDao.remove(entity: TaskEntity) {
        if (entity.seriesId != null) save(ExceptionEntity(entity.seriesId, entity.originDate!!))
        delete(entity.id)
    }

    suspend fun purge(target: Task): Change = change {
        val row = task(target.id)?.task ?: return@change Change.Missing
        if (row.deletedAt == null) return@change Change.Stale(task(target.id)!!.toTask())
        remove(row)
        clearUnusedSeries()
        Change.Saved
    }

    suspend fun maintain(through: LocalDate?, updateTimes: Boolean) = repository.write {
        expired(System.currentTimeMillis() - TRASH_TTL).forEach { remove(it) }
        clearUnusedSeries()
        series().forEach { rollForward(it, through) }
        if (updateTimes) {
            for (row in withPendingReminders()) {
                val task = row.toTask()
                for (reminder in row.reminders) {
                    val updated = task.alarm(reminder.toReminder())
                    if (updated.nextFireAt != reminder.nextFireAt) save(updated)
                }
            }
        }
    }

    suspend fun delivered(reminderId: String, revision: Long, fireAt: Long): Boolean = repository.write {
        val spec = reminder(reminderId) ?: return@write false
        val current = task(spec.taskId)?.toTask() ?: return@write false
        if (spec.revision != revision || !current.active || spec.deliveredForAt != null ||
            fireAt(current, spec.toReminder()) != fireAt) return@write false
        save(spec.copy(deliveredForAt = fireAt, nextFireAt = null))
        true
    }

    suspend fun snooze(reminderId: String, revision: Long, until: Long): Boolean {
        val result = change {
            val spec = reminder(reminderId) ?: return@change Change.Missing
            val row = task(spec.taskId) ?: return@change Change.Missing
            val task = row.toTask()
            if (spec.revision != revision || !task.active || until <= System.currentTimeMillis()) {
                return@change Change.NoChange
            }
            // Only this notification is snoozed. Other displayed reminders remain actionable.
            save(spec.copy(snoozedUntilAt = until, nextFireAt = until, deliveredForAt = null,
                revision = spec.revision + 1))
            save(row.task.copy(revision = task.revision + 1, updatedAt = System.currentTimeMillis()))
            Change.Saved
        }
        return result == Change.Saved
    }
}
