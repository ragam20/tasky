package com.ra.tasky.features.tasks

import com.ra.tasky.common.utils.fireAt
import com.ra.tasky.core.database.data.TaskRow
import com.ra.tasky.core.database.entity.*
import com.ra.tasky.features.tasks.model.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

fun CategoryEntity.toCategory() = Category(id, name, color, icon)

fun SeriesEntity.toRule() = Rule(
    Frequency.valueOf(frequency), intervalCount,
    weekdays.split(',').mapNotNull(String::toIntOrNull).toSet(),
    Policy.valueOf(carryPolicy), endDate
)

fun ReminderEntity.toReminder() = Reminder(
    id, offsetMinutes, customDate?.atStartOfDay()?.plusMinutes(requireNotNull(customMinute).toLong()),
    snoozedUntilAt, deliveredForAt, revision
)

fun TaskRow.toTask(): Task = with(task) {
    Task(
        id, title, notes, categoryId, Priority.valueOf(priority), scheduledDate, scheduledMinute,
        dueDate, dueMinute, steps.sortedBy { it.sortOrder }.map { Step(it.id, it.title, it.done) },
        reminders.map { it.toReminder() }, series?.toRule(), seriesId, originDate,
        completedAt, completedLocalDate, missedAt, deletedAt, revision
    )
}

fun Task.toEntity(createdAt: Long, now: Long, batch: String?) = TaskEntity(
    id, title.trim(), notes, categoryId, priority.name, scheduled, scheduledMinute, due, dueMinute,
    seriesId, origin, completedAt, completedDate, missedAt, deletedAt, revision,
    createdAt, now, batch
)

fun Task.alarm(reminder: Reminder) = with(reminder) {
    ReminderEntity(
        id, this@alarm.id, offset, custom?.toLocalDate(), custom?.toLocalTime()?.toSecondOfDay()?.div(60),
        snoozedUntil, deliveredFor, revision,
        if (active && deliveredFor == null) fireAt(this@alarm, this) else null
    )
}

@Serializable
private data class Template(val steps: List<String>, val offsets: List<Int>, val version: Int = 1)

fun Task.asSeries(id: String): SeriesEntity {
    val day = requireNotNull(scheduled)
    val pattern = requireNotNull(rule)
    val template = Template(steps.map { it.title.trim() }, reminders.mapNotNull { it.offset })
    return SeriesEntity(
        id, day, pattern.frequency.name, pattern.interval,
        pattern.weekdays.sorted().joinToString(","), pattern.policy.name, pattern.end,
        categoryId, title.trim(), notes, priority.name, scheduledMinute,
        due?.let { ChronoUnit.DAYS.between(day, it) }, dueMinute, Json.encodeToString(template)
    )
}

fun SeriesEntity.occurrence(date: LocalDate): Task {
    val defaults = Json.decodeFromString<Template>(template)
    return Task(
        title = title, notes = notes, categoryId = categoryId, priority = Priority.valueOf(priority),
        scheduled = date, scheduledMinute = scheduledMinute, due = dueDays?.let { date.plusDays(it) },
        dueMinute = dueMinute, seriesId = id, origin = date, rule = toRule(),
        steps = defaults.steps.map { Step(title = it) },
        reminders = defaults.offsets.map { Reminder(offset = it) }
    )
}
