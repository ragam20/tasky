package com.ra.tasky.features.calendar.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

fun weekDays(mondayFirst: Boolean): List<DayOfWeek> {
    val firstDay = if (mondayFirst) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    return List(7) { firstDay.plus(it.toLong()) }
}

fun monthGrid(month: YearMonth, mondayFirst: Boolean): List<List<LocalDate?>> {
    val offset = weekDays(mondayFirst).indexOf(month.atDay(1).dayOfWeek)
    return List(42) {
        val day = it - offset + 1
        if (month.isValidDay(day)) month.atDay(day) else null
    }.chunked(7)
}
