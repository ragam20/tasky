package com.ra.tasky.core.database.converter

import androidx.room3.ColumnTypeConverter
import java.time.LocalDate

class Dates {
    @ColumnTypeConverter fun toDate(value: String?): LocalDate? = value?.let(LocalDate::parse)
    @ColumnTypeConverter fun fromDate(value: LocalDate?): String? = value?.toString()
}
