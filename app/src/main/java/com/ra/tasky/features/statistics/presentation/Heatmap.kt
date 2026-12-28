package com.ra.tasky.features.statistics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.monthGrid
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.statistics.service.*
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.tasks.presentation.TaskPanel
import com.ra.tasky.features.tasks.presentation.display
import com.ra.tasky.features.tasks.presentation.label
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

private enum class Metric { ACTIVITY, RATE, STREAK }

// Levels 1–4 are intensities. The other cells have distinct symbols and fills.
private const val FUTURE = -3
private const val NO_DATA = -2
private const val BROKEN = -1

@Composable
private fun Metric.title() = when (this) {
    Metric.ACTIVITY -> tr("Activity", "Aktivitas")
    Metric.RATE -> tr("Rate", "Persentase")
    Metric.STREAK -> tr("Consistency", "Konsistensi")
}

@Composable
private fun DayActivity.description(metric: Metric): String {
    if (consistency == Consistency.FUTURE) return tr("Future date", "Tanggal mendatang")
    return when (metric) {
        Metric.ACTIVITY -> if (completed.isEmpty() && planned.isEmpty()) {
            tr("No activity or scheduled tasks", "Tanpa aktivitas atau jadwal")
        } else tr("Completed · ${completed.size}", "Selesai · ${completed.size}")
        Metric.RATE -> if (rate.planned == 0) tr("No scheduled tasks", "Tidak ada jadwal") else
            tr("On time", "Tepat waktu") + " · ${rate.onTime}/${rate.planned} (${rate.label})"
        Metric.STREAK -> when (consistency) {
            Consistency.ADDED -> tr("Streak increased", "Rangkaian bertambah")
            Consistency.HELD -> tr("Streak retained", "Rangkaian bertahan")
            Consistency.OPEN -> tr("Today is still open", "Hari ini belum berakhir")
            Consistency.BROKEN -> tr("Streak broken", "Rangkaian terputus")
            Consistency.FUTURE -> tr("Future date", "Tanggal mendatang")
        }
    }
}

@Composable
internal fun Heatmap(
    stats: Statistics,
    mondayFirst: Boolean,
    year: Int,
    onYear: (Int) -> Unit,
    onTask: (Task) -> Unit
) {
    var metric by rememberSaveable { mutableStateOf(Metric.ACTIVITY) }
    var monthly by rememberSaveable { mutableStateOf(false) }
    var month by rememberSaveable { mutableIntStateOf(stats.today.monthValue) }
    var pickYear by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val page = YearMonth.of(year, month)
    fun move(by: Int) {
        val next = if (monthly) page.plusMonths(by.toLong()) else page.plusYears(by.toLong())
        month = next.monthValue
        onYear(next.year)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Heatmap", "Peta aktivitas"), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!monthly, { monthly = false }, { Text(tr("Year", "Tahun")) })
                FilterChip(monthly, { monthly = true }, { Text(tr("Month", "Bulan")) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Metric.entries.forEach {
                FilterChip(metric == it, { metric = it }, { Text(it.title()) })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { move(-1) }) {
                Icon(Icons.Rounded.ChevronLeft, if (monthly) tr("Previous month", "Bulan sebelumnya") else
                    tr("Previous year", "Tahun sebelumnya"))
            }
            TextButton(onClick = { pickYear = true }, modifier = Modifier.weight(1f)) {
                val period = if (monthly) page.atDay(1).display("MMMM yyyy") else "$year"
                Text(period, style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.ArrowDropDown, tr("Choose year", "Pilih tahun"))
            }
            IconButton(onClick = { move(1) }) {
                Icon(Icons.Rounded.ChevronRight, if (monthly) tr("Next month", "Bulan selanjutnya") else
                    tr("Next year", "Tahun selanjutnya"))
            }
        }
        if (monthly) {
            MonthMap(stats, page, metric, mondayFirst) { selected = it }
        } else {
            key(year, mondayFirst) { YearMap(stats, year, metric, mondayFirst) { selected = it } }
        }
        Legend(metric)
        Text(
            tr("Tap a day for details.", "Ketuk tanggal untuk melihat rincian."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
        )
    }
    if (pickYear) {
        AlertDialog(
            onDismissRequest = { pickYear = false },
            title = { Text(tr("Choose year", "Pilih tahun")) },
            text = {
                val latest = maxOf(year, stats.today.year + 1)
                val first = minOf(year, stats.today.year - 100)
                LazyColumn(Modifier.heightIn(max = 320.dp), state = rememberLazyListState((latest - year - 2).coerceAtLeast(0))) {
                    items(latest - first + 1) { i ->
                        val value = latest - i
                        Row(
                            Modifier.fillMaxWidth().clickable { onYear(value); pickYear = false }.padding(15.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$value", style = MaterialTheme.typography.bodyLarge)
                            if (value == year) Icon(Icons.Rounded.Check, tr("Selected", "Dipilih"))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickYear = false }) { Text(tr("Cancel", "Batal")) }
            }
        )
    }
    selected?.let { date ->
        DayDetail(stats, stats.day(date), metric, onTask, onDismiss = { selected = null })
    }
}

@Composable
private fun MonthMap(
    stats: Statistics, month: YearMonth, metric: Metric, mondayFirst: Boolean, select: (LocalDate) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth()) {
        weekDays(mondayFirst).forEach {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(it.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Column {
        monthGrid(month, mondayFirst).filter { week -> week.any { it != null } }.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(stats, date, metric, true, Modifier.fillMaxWidth().heightIn(min = 44.dp), select)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearMap(
    stats: Statistics, year: Int, metric: Metric, mondayFirst: Boolean, select: (LocalDate) -> Unit
) {
    val weekdays = weekDays(mondayFirst)
    val first = LocalDate.of(year, 1, 1).with(TemporalAdjusters.previousOrSame(weekdays.first()))
    val weeks = (LocalDate.of(year, 12, 31).toEpochDay() - first.toEpochDay()).toInt() / 7 + 1
    val current = (stats.today.toEpochDay() - first.toEpochDay()).toInt() / 7
    val initial = if (year == stats.today.year) maxOf(0, current - 4) else 0
    val locale = LocalConfiguration.current.locales[0]
    val cell = with(LocalDensity.current) { maxOf(26.dp, 19.sp.toDp()) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Spacer(Modifier.height(cell))
            weekdays.forEach { day ->
                Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                    Text(day.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        LazyRow(state = rememberLazyListState(initial), modifier = Modifier.weight(1f)) {
            items(weeks) { week ->
                val start = first.plusWeeks(week.toLong())
                Column {
                    Box(Modifier.size(cell), contentAlignment = Alignment.Center) {
                        val end = start.plusDays(6)
                        if (end.year == year && end.dayOfMonth <= 7) {
                            Text(end.display("MMM"), fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
                                softWrap = false, modifier = Modifier.wrapContentWidth(unbounded = true))
                        }
                    }
                    repeat(7) {
                        val date = start.plusDays(it.toLong())
                        if (date.year == year) DayCell(stats, date, metric, false, Modifier.size(cell), select)
                        else Spacer(Modifier.size(cell))
                    }
                }
            }
        }
    }
}

@Composable
private fun heatColor(metric: Metric, level: Int): Color {
    val colors = MaterialTheme.colorScheme
    return when (level) {
        FUTURE -> colors.surface
        NO_DATA -> colors.surfaceContainerHigh
        BROKEN -> colors.error
        0 -> lerp(colors.surface, colors.onSurface, .16f)
        else -> lerp(colors.surface, colors.primary, if (metric == Metric.STREAK) 1f else .15f + .85f * level / 4)
    }
}

private fun DayActivity.level(metric: Metric): Int = when {
    consistency == Consistency.FUTURE -> FUTURE
    metric == Metric.STREAK -> when (consistency) {
        Consistency.BROKEN -> BROKEN
        Consistency.ADDED -> 1
        else -> 0
    }
    metric == Metric.ACTIVITY && completed.isNotEmpty() -> completed.size.coerceAtMost(4)
    planned.isEmpty() -> NO_DATA
    metric == Metric.ACTIVITY -> 0
    rate.onTime == 0 -> 0
    else -> ((rate.onTime * 4 + rate.planned - 1) / rate.planned).coerceAtMost(4)
}

@Composable
private fun DayCell(
    stats: Statistics, date: LocalDate, metric: Metric, monthly: Boolean,
    modifier: Modifier, select: (LocalDate) -> Unit
) {
    val day = remember(stats, date) { stats.day(date) }
    val label = date.display("EEEE, d MMMM yyyy") + " · " + day.description(metric)
    val colors = MaterialTheme.colorScheme
    val level = day.level(metric)
    val fill = heatColor(metric, level)
    val shape = RoundedCornerShape(if (monthly) 8.dp else 5.dp)
    val border = when {
        date == stats.today -> Modifier.border(2.dp, colors.primary, shape).padding(3.dp)
        level == FUTURE -> Modifier.border(1.dp, colors.outlineVariant, shape)
        else -> Modifier
    }
    val text = if (fill.luminance() > .18f) Color.Black else Color.White
    Box(
        modifier.clickable(role = Role.Button) { select(date) }.semantics { contentDescription = label }
            .padding(2.dp).then(border).background(fill, shape),
        contentAlignment = Alignment.Center
    ) {
        if (monthly) {
            Text("${date.dayOfMonth}", modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelMedium, color = text,
                fontWeight = if (date == stats.today) FontWeight.Bold else FontWeight.Normal)
        }
        CellSymbol(level, fill, Modifier.align(if (monthly) Alignment.BottomEnd else Alignment.Center)
            .padding(horizontal = 2.dp))
    }
}

@Composable
private fun CellSymbol(level: Int, fill: Color, modifier: Modifier) {
    val mark = when (level) {
        NO_DATA -> "–"
        BROKEN -> "×"
        0 -> "·"
        else -> return
    }
    val color = if (fill.luminance() > .18f) Color.Black else Color.White
    Text(mark, modifier.clearAndSetSemantics {}, color = color, fontSize = 11.sp, lineHeight = 11.sp)
}

@Composable
private fun Legend(metric: Metric) {
    val levels = when (metric) {
        Metric.ACTIVITY -> listOf(0 to "0", 1 to "1", 2 to "2", 3 to "3", 4 to "4+")
        Metric.RATE -> listOf(0 to "0%", 1 to "1–25%", 2 to "26–50%", 3 to "51–75%", 4 to "76–100%")
        Metric.STREAK -> listOf(1 to tr("Added", "Bertambah"), 0 to tr("Held", "Bertahan"), BROKEN to tr("Broken", "Terputus"))
    }
    val extra = if (metric == Metric.STREAK) emptyList() else listOf(NO_DATA to tr("No data", "Tanpa data"))
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        (levels + extra + (FUTURE to tr("Future", "Mendatang"))).forEach { (level, title) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val shape = RoundedCornerShape(3.dp)
                val fill = heatColor(metric, level)
                Box(Modifier.size(15.dp).background(fill, shape)
                    .then(if (level == FUTURE) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier)) {
                    CellSymbol(level, fill, Modifier.align(Alignment.Center))
                }
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DayDetail(
    stats: Statistics, day: DayActivity, metric: Metric, onTask: (Task) -> Unit, onDismiss: () -> Unit
) {
    val relevant = when (metric) {
        Metric.ACTIVITY -> day.completed
        Metric.RATE -> day.planned
        Metric.STREAK -> (day.completed + day.planned).distinctBy { it.id }
    }
    TaskPanel(day.date.display("EEE, d MMM yyyy"), onDismiss) {
        Text(day.description(metric), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        if (day.consistency != Consistency.FUTURE) {
            val explanation = when (metric) {
                Metric.ACTIVITY -> tr("Tasks completed on this date.", "Tugas yang diselesaikan pada tanggal ini.")
                Metric.RATE -> tr(
                    "Scheduled tasks completed on or before this date.",
                    "Tugas terjadwal yang selesai pada tanggal ini atau sebelumnya."
                )
                Metric.STREAK -> when (day.consistency) {
                    Consistency.ADDED -> tr("At least one task was completed.", "Setidaknya satu tugas selesai.")
                    Consistency.HELD -> tr("No tasks were scheduled or completed.", "Tidak ada tugas terjadwal atau selesai.")
                    Consistency.OPEN -> tr("Finish a task today to keep your streak.", "Selesaikan tugas hari ini untuk menjaga rangkaian.")
                    else -> tr("The day ended with scheduled tasks and no completions.", "Hari berakhir dengan tugas terjadwal tanpa penyelesaian.")
                }
            }
            Text(explanation, style = MaterialTheme.typography.bodyMedium)
        }
        if (relevant.isEmpty()) {
            Text(tr("No matching tasks", "Tidak ada tugas terkait"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        relevant.forEach { task ->
            Surface(
                onClick = { onDismiss(); onTask(task) }, shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.bodyLarge)
                        val status = if (metric == Metric.RATE && task.completedDate != null) {
                            val timing = if (task.finishedBy(day.date)) tr("On time", "Tepat waktu") else tr("Late", "Terlambat")
                            timing + " · " + task.completedDate.display()
                        } else task.status(stats.now).label()
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, null)
                }
            }
        }
    }
}
