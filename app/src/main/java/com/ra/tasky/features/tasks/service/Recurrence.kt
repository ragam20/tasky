package com.ra.tasky.features.tasks.service

import com.ra.tasky.common.utils.localInstant
import com.ra.tasky.core.database.data.TaskDao
import com.ra.tasky.core.database.entity.SeriesEntity
import com.ra.tasky.features.tasks.occurrence
import com.ra.tasky.features.tasks.model.Policy
import com.ra.tasky.features.tasks.toRule
import com.ra.tasky.features.tasks.toTask
import com.ra.tasky.features.tasks.model.Frequency
import com.ra.tasky.features.tasks.model.Rule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters.previousOrSame

/** First slot strictly after the given day. Always calculate from the anchor, including month ends. */
fun nextSlot(anchor: LocalDate, rule: Rule, after: LocalDate): LocalDate? {
    val every = rule.interval.toLong()
    if (every < 1) return null
    val date = if (after < anchor) anchor else when (rule.frequency) {
        Frequency.DAILY -> anchor.plusDays((ChronoUnit.DAYS.between(anchor, after) / every + 1) * every)
        Frequency.MONTHLY -> {
            val months = ChronoUnit.MONTHS.between(YearMonth.from(anchor), YearMonth.from(after))
            val offset = months / every * every
            anchor.plusMonths(offset).takeIf { it > after } ?: anchor.plusMonths(offset + every)
        }
        Frequency.WEEKLY -> {
            val days = rule.weekdays.ifEmpty { setOf(anchor.dayOfWeek.value) }.sorted()
            val start = anchor.with(previousOrSame(DayOfWeek.MONDAY))
            val weeks = ChronoUnit.WEEKS.between(start, after)
            val week = start.plusWeeks(weeks / every * every)
            days.map { week.plusDays(it - 1L) }.firstOrNull { it > after }
                ?: week.plusWeeks(every).plusDays(days.first() - 1L)
        }
    }
    return date.takeIf { rule.end == null || it <= rule.end }
}

internal suspend fun TaskDao.rollForward(series: SeriesEntity, through: LocalDate? = null) {
    val today = LocalDate.now()
    val rule = series.toRule()
    val existing = occurrences(series.id).associateBy { it.task.originDate }
    val skipped = exceptions(series.id).mapTo(hashSetOf()) { it.originDate }
    val leadDays = series.occurrence(series.anchorDate).reminders.maxOfOrNull {
        (it.offset ?: 0).toLong() / 1440 + 1
    } ?: 1
    val horizon = today.plusDays(leadDays)

    fun slot(after: LocalDate): LocalDate? = nextSlot(series.anchorDate, rule, after)
        ?.takeIf { series.stoppedBefore == null || it < series.stoppedBefore }

    // Waiting series have only one open occurrence. Skipping a deleted slot never revives it.
    if (rule.policy == Policy.WAIT) {
        if (existing.values.any { it.task.completedAt == null && it.task.deletedAt == null }) return
        val last = existing.values.lastOrNull()?.task
        var cursor = maxOf(last?.originDate ?: series.anchorDate.minusDays(1), last?.completedLocalDate ?: LocalDate.MIN)
        var next = slot(cursor)
        while (next != null && next in skipped) {
            cursor = next
            next = slot(cursor)
        }
        if (next != null) store(series.occurrence(next))
        return
    }

    // Keep the next occurrence available even between infrequent monthly or weekly slots.
    // A calendar jump additionally materializes only the requested month.
    var generatedThrough = horizon
    suspend fun fill(start: LocalDate, end: LocalDate, includeNext: Boolean) {
        var day = slot(start.minusDays(1))
        while (day != null && (day <= end || includeNext)) {
            val next = slot(day)
            val missed = rule.policy == Policy.MISS && next != null && next <= today
            val row = existing[day]
            if (day !in skipped) {
                if (row == null) {
                    val task = series.occurrence(day)
                    store(if (missed) task.copy(missedAt = next!!.atStartOfDay().localInstant()) else task)
                } else if (missed && row.toTask().active) {
                    store(row.toTask().copy(missedAt = next!!.atStartOfDay().localInstant()), row)
                }
                if (day > end) {
                    generatedThrough = day
                    break
                }
            }
            day = next
        }
    }
    fill(series.anchorDate, horizon, true)
    if (through != null && through > horizon) {
        val first = through.withDayOfMonth(1)
        fill(maxOf(first, generatedThrough.plusDays(1)), through, false)
    }
}
