package com.ra.tasky.features.tasks.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.categories.presentation.CategorySheet
import com.ra.tasky.features.settings.model.Grouping
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Priority
import com.ra.tasky.features.tasks.model.Status
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.trash.presentation.TrashSheet
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

private enum class Bucket { TODAY, INBOX, UPCOMING, ALL }
private enum class Panel { MENU, FILTER, VIEW, CATEGORIES, TRASH }

@Composable
private fun Bucket.title(): String = when (this) {
    Bucket.TODAY -> tr("Today", "Hari ini")
    Bucket.INBOX -> tr("Inbox", "Kotak masuk")
    Bucket.UPCOMING -> tr("Upcoming", "Mendatang")
    Bucket.ALL -> tr("All tasks", "Semua tugas")
}

private fun Bucket.contains(task: Task, today: LocalDate): Boolean = when (this) {
    Bucket.TODAY -> task.today(today)
    Bucket.INBOX -> task.scheduled == null && task.due == null
    Bucket.UPCOMING -> task.active && (task.scheduled ?: task.due)?.isAfter(today) == true
    Bucket.ALL -> true
}

private data class TaskGroup(val title: String, val tasks: List<Task>, val status: Status? = null)

@Composable
private fun groups(
    tasks: List<Task>, categories: List<Category>, grouping: Grouping, now: LocalDateTime
): List<TaskGroup> {
    val result = mutableListOf<TaskGroup>()
    when (grouping) {
        Grouping.STATUS -> {
            val sections = tasks.groupBy { it.status(now) }
            listOf(Status.OVERDUE, Status.PENDING, Status.MISSED, Status.COMPLETED).forEach { status ->
                sections[status]?.let { result += TaskGroup(status.label(), it, status) }
            }
        }
        Grouping.CATEGORY -> {
            val sections = tasks.groupBy { it.categoryId }
            categories.forEach { category ->
                sections[category.id]?.let { result += TaskGroup(category.label(), it) }
            }
        }
        Grouping.PRIORITY -> {
            val sections = tasks.groupBy { it.priority }
            Priority.entries.reversed().forEach { key ->
                sections[key]?.let { result += TaskGroup(key.label(), it) }
            }
        }
        Grouping.TIME -> {
            val sections = tasks.groupBy { it.scheduled ?: it.due }
            sections.keys.sortedWith(nullsLast()).forEach { date ->
                val title = date?.display("EEE, d MMM yyyy") ?: tr("No date", "Tanpa tanggal")
                result += TaskGroup(title, sections.getValue(date))
            }
        }
    }
    return result
}

@Composable
fun TasksScreen(
    tasks: List<Task>,
    categories: List<Category>,
    settings: Settings,
    now: LocalDateTime,
    actions: TaskActions
) {
    val today = now.toLocalDate()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var bucket by rememberSaveable { mutableStateOf(Bucket.TODAY) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val query = rememberTextFieldState()
    val search = query.text.toString()
    var filters by rememberSaveable { mutableStateOf(TaskFilters()) }
    val filtered = search.isNotBlank() || filters.count > 0
    var completedOpen by rememberSaveable(bucket, filtered) { mutableStateOf(filtered) }
    val visible = remember(tasks, now, search, filters, bucket) {
        tasks.filter {
            it.deletedAt == null && bucket.contains(it, today) && filters.accepts(it, now) &&
                (search.isBlank() || it.title.contains(search.trim(), true) || it.notes.contains(search.trim(), true))
        }.sortedWith(filters.order())
    }
    val byCategory = remember(categories) { categories.associateBy { it.id } }
    val sections = groups(visible, categories, settings.grouping, now)
    fun showTop() {
        scope.launch { listState.scrollToItem(0) }
    }
    fun add() {
        when (bucket) {
            Bucket.TODAY -> actions.add(today)
            Bucket.INBOX, Bucket.ALL -> actions.add(null)
            Bucket.UPCOMING -> context.chooseDate(today.plusDays(1), settings.mondayFirst, today.plusDays(1)) {
                actions.add(it)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item("top") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            today.display("EEEE, d MMMM"), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(tr("Tasks", "Tugas"), style = MaterialTheme.typography.headlineMedium)
                    }
                    if (visible.isNotEmpty()) Progress(visible, settings.motion)
                    IconButton(onClick = { panel = Panel.VIEW }) {
                        Icon(Icons.Rounded.ViewAgenda, tr("List layout", "Tampilan daftar"))
                    }
                    Box {
                        IconButton(onClick = { panel = Panel.MENU }) {
                            Icon(Icons.Rounded.MoreVert, tr("More options", "Opsi lain"))
                        }
                        DropdownMenu(expanded = panel == Panel.MENU, onDismissRequest = { panel = null }) {
                            DropdownMenuItem(
                                text = { Text(tr("Categories", "Kategori")) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, null) },
                                onClick = { panel = Panel.CATEGORIES }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("Trash", "Sampah")) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                                onClick = { panel = Panel.TRASH }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    state = query, modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine, placeholder = { Text(tr("Search tasks or notes", "Cari tugas atau catatan")) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { focus.clearFocus() },
                    shape = MaterialTheme.shapes.large,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f)
                    ),
                    trailingIcon = {
                        Row {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { query.clearText(); focus.clearFocus() }) {
                                    Icon(Icons.Rounded.Close, tr("Clear search", "Hapus pencarian"))
                                }
                            }
                            IconButton(onClick = { focus.clearFocus(); panel = Panel.FILTER }) {
                                BadgedBox(badge = {
                                    if (filters.count > 0) Badge { Text(filters.count.toString()) }
                                }) { Icon(Icons.Rounded.Tune, tr("Filters & sorting", "Filter & urutan")) }
                            }
                        }
                    }
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Bucket.entries.forEach { option ->
                        FilterChip(
                            selected = bucket == option, onClick = { bucket = option; focus.clearFocus(); showTop() },
                            label = { Text(option.title()) }, shape = MaterialTheme.shapes.large,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            if (visible.isEmpty()) {
                item("empty") {
                    if (filtered) {
                        EmptyState(
                            Icons.Rounded.Search, tr("No matches", "Tidak ada hasil"),
                            tr("Try a different search or filter.", "Coba kata kunci atau filter lain."),
                            tr("Clear filters", "Hapus filter")
                        ) { query.clearText(); filters = TaskFilters(); focus.clearFocus() }
                    } else {
                        EmptyBucket(bucket, ::add)
                    }
                }
            }
            sections.forEach { section ->
                val completed = section.status == Status.COMPLETED
                val overdue = section.status == Status.OVERDUE
                item {
                    val toggle = if (completed) Modifier.clickable { completedOpen = !completedOpen } else Modifier
                    Row(
                        Modifier.fillMaxWidth().then(toggle).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (overdue) Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            section.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, false),
                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Hint(section.tasks.size.toString())
                        HorizontalDivider(Modifier.weight(.25f), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .16f))
                        if (completed) {
                            Icon(
                                if (completedOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                if (completedOpen) tr("Collapse", "Ciutkan") else tr("Expand", "Perluas")
                            )
                        }
                    }
                }
                if (!completed || completedOpen) {
                    items(section.tasks, key = { it.id }) { task ->
                        TaskRow(task, byCategory[task.categoryId], settings, now, actions)
                    }
                }
            }
        }
        AddTaskButton(Modifier.align(Alignment.BottomEnd), ::add)
    }
    val close = { panel = null }
    when (panel) {
        Panel.CATEGORIES -> CategorySheet(categories, actions, close)
        Panel.TRASH -> TrashSheet(tasks, now, actions, close)
        Panel.FILTER -> FilterPanel(filters, categories, settings, close) {
            filters = it
            close()
            showTop()
        }
        Panel.VIEW -> ViewPanel(settings, actions, close)
        else -> Unit
    }
}

@Composable
private fun Progress(tasks: List<Task>, motion: Motion) {
    val count = tasks.count { it.completed }
    val ratio = count.toFloat() / tasks.size
    val fraction = if (motion == Motion.MINIMAL) ratio else animateFloatAsState(ratio).value
    Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction }, modifier = Modifier.matchParentSize(), strokeWidth = 3.dp,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = .16f)
        )
        Text(
            "$count/${tasks.size}", modifier = Modifier.padding(8.dp),
            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyBucket(bucket: Bucket, add: () -> Unit) {
    val (icon, title, hint) = when (bucket) {
        Bucket.TODAY -> Triple(
            Icons.Rounded.Today, tr("Your day is clear", "Hari ini masih kosong"),
            tr("Add a task to plan your day.", "Tambah tugas untuk merencanakan harimu.")
        )
        Bucket.INBOX -> Triple(
            Icons.Rounded.Inbox, tr("Inbox is empty", "Kotak masuk kosong"),
            tr("Keep tasks without a schedule or deadline here.", "Simpan tugas tanpa jadwal atau tenggat di sini.")
        )
        Bucket.UPCOMING -> Triple(
            Icons.Rounded.Event, tr("Nothing coming up", "Belum ada jadwal mendatang"),
            tr("Pick a future date for your next task.", "Pilih tanggal mendatang untuk tugas berikutnya.")
        )
        Bucket.ALL -> Triple(
            Icons.Rounded.TaskAlt, tr("No tasks yet", "Belum ada tugas"),
            tr("Your tasks will appear here.", "Semua tugas akan muncul di sini.")
        )
    }
    EmptyState(icon, title, hint, tr("Add task", "Tambah tugas"), add)
}
