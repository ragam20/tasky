package com.ra.tasky.features.calendar.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.monthGrid
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.tasks.presentation.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

private fun YearMonth.page() = (year - 1) * 12 + monthValue - 1
private fun monthAt(page: Int) = YearMonth.of(page / 12 + 1, page % 12 + 1)

@Composable
fun CalendarScreen(
    tasks: List<Task>,
    categories: List<Category>,
    settings: Settings,
    now: LocalDateTime,
    actions: TaskActions,
    initialDate: LocalDate
) {
    val today = now.toLocalDate()
    val scope = rememberCoroutineScope()
    var preferredDay by rememberSaveable { mutableIntStateOf(initialDate.dayOfMonth) }
    val pager = rememberPagerState(initialPage = YearMonth.from(initialDate).page()) { 9999 * 12 }
    val month = monthAt(pager.currentPage)
    val date = month.atDay(minOf(preferredDay, month.lengthOfMonth()))
    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    val events = remember(tasks) { tasks.filter { it.deletedAt == null } }
    val scheduled = remember(events) { events.mapNotNull { it.scheduled }.toSet() }
    val deadlines = remember(events) { events.mapNotNull { it.due }.toSet() }
    val agenda = remember(events, date) {
        events.filter { it.on(date) }.sortedWith(compareBy<Task> { it.completed }.thenBy {
            if (it.scheduled == date) it.scheduledMinute ?: 1440 else it.dueMinute ?: 1440
        })
    }
    val byCategory = remember(categories) { categories.associateBy { it.id } }
    fun jump(target: LocalDate) {
        preferredDay = target.dayOfMonth
        scope.launch { pager.scrollToPage(YearMonth.from(target).page()) }
    }
    fun step(delta: Int) {
        scope.launch {
            val page = pager.currentPage + delta
            if (settings.motion == Motion.MINIMAL) pager.scrollToPage(page)
            else pager.animateScrollToPage(page)
        }
    }
    LaunchedEffect(month) { actions.showMonth(month.atEndOfMonth()) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item("month") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("Calendar", "Kalender"), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    TextButton(onClick = { jump(today) }) {
                        Icon(Icons.Rounded.Today, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Today", "Hari ini"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface.copy(alpha = .97f)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { choosingMonth = true }, modifier = Modifier.weight(1f)) {
                                Text(
                                    month.atDay(1).display("MMMM yyyy"), modifier = Modifier.weight(1f, false),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Icon(Icons.Rounded.ArrowDropDown, tr("Choose month and year", "Pilih bulan dan tahun"))
                            }
                            IconButton(onClick = { step(-1) }, enabled = pager.currentPage > 0) {
                                Icon(Icons.Rounded.ChevronLeft, tr("Previous month", "Bulan sebelumnya"))
                            }
                            IconButton(onClick = { step(1) }, enabled = pager.currentPage < pager.pageCount - 1) {
                                Icon(Icons.Rounded.ChevronRight, tr("Next month", "Bulan berikutnya"))
                            }
                        }
                        val locale = LocalConfiguration.current.locales[0]
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            weekDays(settings.mondayFirst).forEach { day ->
                                Text(
                                    day.getDisplayName(TextStyle.SHORT, locale), Modifier.weight(1f),
                                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalPager(state = pager) { page ->
                            val weeks = remember(page, settings.mondayFirst) { monthGrid(monthAt(page), settings.mondayFirst) }
                            Column(Modifier.fillMaxWidth()) {
                                weeks.forEach { week ->
                                    Row(Modifier.fillMaxWidth()) {
                                        week.forEach { day ->
                                            if (day == null) {
                                                Spacer(Modifier.weight(1f).height(44.dp))
                                            } else {
                                                DateCell(
                                                    day, day == date, day == today, day in scheduled, day in deadlines
                                                ) { preferredDay = day.dayOfMonth }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Legend(tr("Scheduled", "Jadwal"), false)
                            Legend(tr("Deadline", "Tenggat"), true)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        date.display("EEEE, d MMMM"), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, false)
                    )
                    Hint(agenda.size.toString())
                }
            }
            if (agenda.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.EventAvailable, tr("A clear day", "Jadwal kosong"),
                        tr("Nothing scheduled or due on this date.", "Tidak ada jadwal atau tenggat pada tanggal ini."),
                        tr("Add task", "Tambah tugas")
                    ) { actions.add(date) }
                }
            }
            items(agenda, key = { it.id }) { task ->
                TaskRow(task, byCategory[task.categoryId], settings, now, actions)
            }
        }
        AddTaskButton(Modifier.align(Alignment.BottomEnd)) { actions.add(date) }
    }
    if (choosingMonth) {
        MonthPicker(month, onDismiss = { choosingMonth = false }) { target ->
            choosingMonth = false
            scope.launch { pager.scrollToPage(target.page()) }
        }
    }
}

@Composable
private fun RowScope.DateCell(
    date: LocalDate,
    isSelected: Boolean,
    today: Boolean,
    scheduled: Boolean,
    due: Boolean,
    onSelect: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val outline = if (today) Modifier.border(1.dp, colors.primary, CircleShape) else Modifier
    val description = listOfNotNull(
        date.display("EEEE, d MMMM yyyy"),
        if (today) tr("Today", "Hari ini") else null,
        if (scheduled) tr("Scheduled", "Jadwal") else null,
        if (due) tr("Deadline", "Tenggat") else null
    ).joinToString(", ")
    Box(
        Modifier.weight(1f).heightIn(min = 44.dp)
            .clip(CircleShape).clickable(role = Role.Button, onClick = onSelect)
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
                onClick { onSelect(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.sizeIn(minWidth = 40.dp, minHeight = 40.dp).then(outline).padding(3.dp)
                .background(if (isSelected) colors.primary else Color.Transparent, CircleShape)
                .padding(vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Text(
                date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (today || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) colors.onPrimary else colors.onSurface,
                textAlign = TextAlign.Center
            )
            Row(Modifier.height(7.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (scheduled) Marker(false, if (isSelected) colors.onPrimary else colors.primary)
                if (due) Marker(true, if (isSelected) colors.onPrimary else colors.error)
            }
        }
    }
}

@Composable
private fun Legend(label: String, deadline: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Marker(deadline, if (deadline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        Hint(label)
    }
}

@Composable
private fun Marker(deadline: Boolean, color: Color) {
    Canvas(Modifier.size(6.dp)) {
        if (!deadline) drawCircle(color) else {
            drawPath(Path().apply {
                moveTo(size.width / 2, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }, color)
        }
    }
}

@Composable
private fun MonthPicker(month: YearMonth, onDismiss: () -> Unit, onPick: (YearMonth) -> Unit) {
    var year by rememberSaveable { mutableStateOf(month.year.toString()) }
    var selectedMonth by rememberSaveable { mutableStateOf(month.month) }
    val locale = LocalConfiguration.current.locales[0]
    val number = year.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Month and year", "Bulan dan tahun")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { year = (number - 1).toString() }, enabled = number > 1) {
                        Icon(Icons.Rounded.ChevronLeft, tr("Previous year", "Tahun sebelumnya"))
                    }
                    OutlinedTextField(
                        year, onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) year = it },
                        label = { Text(tr("Year", "Tahun")) }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = number < 1
                    )
                    IconButton(onClick = { year = (number + 1).toString() }, enabled = number < 9999) {
                        Icon(Icons.Rounded.ChevronRight, tr("Next year", "Tahun berikutnya"))
                    }
                }
                Month.values().toList().chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { candidate ->
                            FilterChip(
                                selected = selectedMonth == candidate, onClick = { selectedMonth = candidate },
                                label = { Text(candidate.getDisplayName(TextStyle.SHORT, locale)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = number > 0, onClick = { onPick(YearMonth.of(number, selectedMonth)) }) {
                Text(tr("Show month", "Tampilkan"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Batal")) } }
    )
}
