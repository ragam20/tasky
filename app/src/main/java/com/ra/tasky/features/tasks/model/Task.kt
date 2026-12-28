package com.ra.tasky.features.tasks.model

import java.io.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

enum class Priority { NONE, LOW, MEDIUM, HIGH, URGENT }
enum class Status { TRASH, COMPLETED, MISSED, OVERDUE, PENDING }
enum class Frequency { DAILY, WEEKLY, MONTHLY }
enum class Policy { KEEP, MISS, WAIT }

data class Category(
    val id: String = newId(),
    val name: String,
    val color: Int,
    val icon: String
) : Serializable

data class Step(val id: String = newId(), val title: String, val done: Boolean = false) : Serializable

data class Reminder(
    val id: String = newId(),
    val offset: Int? = null,
    val custom: LocalDateTime? = null,
    val snoozedUntil: Long? = null,
    val deliveredFor: Long? = null,
    val revision: Long = 0
) : Serializable

data class Rule(
    val frequency: Frequency = Frequency.DAILY,
    val interval: Int = 1,
    val weekdays: Set<Int> = emptySet(), // ISO Monday = 1
    val policy: Policy = Policy.MISS,
    val end: LocalDate? = null
) : Serializable

data class Task(
    val id: String = newId(),
    val title: String = "",
    val notes: String = "",
    val categoryId: String = "personal",
    val priority: Priority = Priority.NONE,
    val scheduled: LocalDate? = null,
    val scheduledMinute: Int? = null,
    val due: LocalDate? = null,
    val dueMinute: Int? = null,
    val steps: List<Step> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val rule: Rule? = null,
    val seriesId: String? = null,
    val origin: LocalDate? = null,
    val completedAt: Long? = null,
    val completedDate: LocalDate? = null,
    val missedAt: Long? = null,
    val deletedAt: Long? = null,
    val revision: Long = 0
) : Serializable {
    val completed get() = completedAt != null
    val active get() = !completed && deletedAt == null && missedAt == null

    fun status(now: LocalDateTime = LocalDateTime.now()): Status = when {
        deletedAt != null -> Status.TRASH
        completed -> Status.COMPLETED
        missedAt != null -> Status.MISSED
        due != null && (if (dueMinute == null) due < now.toLocalDate()
            else now > due.atStartOfDay().plusMinutes(dueMinute.toLong())) -> Status.OVERDUE
        else -> Status.PENDING
    }

    fun today(day: LocalDate): Boolean = deletedAt == null &&
        (completedDate == day || (active && (scheduled ?: due)?.let { it <= day } == true))

    fun on(day: LocalDate): Boolean = deletedAt == null && (scheduled == day || due == day)
}
