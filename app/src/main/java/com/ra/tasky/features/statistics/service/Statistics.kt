package com.ra.tasky.features.statistics.service

import com.ra.tasky.features.tasks.model.Status
import com.ra.tasky.features.tasks.model.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

internal data class Rate(val onTime: Int, val planned: Int) {
    val percent = if (planned == 0) null else (onTime * 100.0 / planned).roundToInt()
    val label get() = percent?.let { "$it%" } ?: "—"
}

internal enum class Consistency { ADDED, HELD, BROKEN, OPEN, FUTURE }

internal fun Task.finishedBy(day: LocalDate) = completed && completedDate?.let { it <= day } == true

internal class DayActivity(
    val date: LocalDate,
    val completed: List<Task>,
    val planned: List<Task>,
    today: LocalDate
) {
    val consistency = when {
        date > today -> Consistency.FUTURE
        completed.isNotEmpty() -> Consistency.ADDED
        planned.isEmpty() -> Consistency.HELD
        date == today -> Consistency.OPEN
        else -> Consistency.BROKEN
    }
    val rate = if (date > today) Rate(0, 0) else Rate(planned.count { it.finishedBy(date) }, planned.size)
}

internal class Statistics(tasks: List<Task>, val now: LocalDateTime) {
    val today = now.toLocalDate()
    private val visible = tasks.filter { it.deletedAt == null }.distinctBy { it.id }
    private val planned = visible.filter { it.scheduled != null }.groupBy { it.scheduled!! }
    private val activity = visible.filter { it.finishedBy(today) }
    private val history = activity.groupBy { it.completedDate!! }
    val completed = activity.size
    val pending = visible.count { it.status(now) == Status.PENDING }
    val overdue = visible.count { it.status(now) == Status.OVERDUE }
    val categories = activity.groupingBy { it.categoryId }.eachCount()
    val weekdays = activity.groupingBy { it.completedDate!!.dayOfWeek }.eachCount()
    val bestDays = weekdays.filterValues { it == weekdays.values.maxOrNull() }.keys.sorted()
    val currentStreak: Int
    val longestStreak: Int
    val rate: Rate

    init {
        var current = 0
        var longest = 0
        var onTime = 0
        var total = 0
        // Dates without either event keep the streak unchanged and can be skipped.
        for (date in (planned.keys + history.keys).sorted()) {
            if (date > today) break
            val day = day(date)
            onTime += day.rate.onTime
            total += day.rate.planned
            when (day.consistency) {
                Consistency.ADDED -> current++
                Consistency.BROKEN -> current = 0
                else -> Unit
            }
            longest = maxOf(current, longest)
        }
        currentStreak = current
        longestStreak = longest
        rate = Rate(onTime, total)
    }

    fun day(date: LocalDate) = DayActivity(date, history[date].orEmpty(), planned[date].orEmpty(), today)

    // Clip the first and last weeks to the selected year.
    fun trend(year: Int, weekly: Boolean, firstDay: DayOfWeek): Map<LocalDate, Int> {
        val yearStart = LocalDate.of(year, 1, 1)
        val last = minOf(yearStart.plusYears(1).minusDays(1), today)
        val values = linkedMapOf<LocalDate, Int>()
        var date = yearStart
        while (date <= last) {
            val start = if (weekly) maxOf(yearStart, date.with(TemporalAdjusters.previousOrSame(firstDay)))
                else date.withDayOfMonth(1)
            values[start] = (values[start] ?: 0) + history[date].orEmpty().size
            date = date.plusDays(1)
        }
        return values
    }
}
