package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.categories.presentation.symbol
import com.ra.tasky.features.settings.model.Density
import com.ra.tasky.features.settings.model.Grouping
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalDateTime

internal enum class TaskSort { DATE, PRIORITY, NAME }

internal data class TaskFilters(
    val categoryId: String? = null,
    val priority: Priority? = null,
    val status: Status? = null,
    val recurring: Boolean? = null,
    val start: LocalDate? = null,
    val end: LocalDate? = null,
    val sort: TaskSort = TaskSort.DATE
) : Serializable {
    val count: Int get() = listOfNotNull(categoryId, priority, status, recurring, start ?: end).size

    fun accepts(task: Task, now: LocalDateTime): Boolean {
        fun inRange(date: LocalDate?) = date != null &&
            (start == null || date >= start) && (end == null || date <= end)
        return (categoryId == null || task.categoryId == categoryId) &&
            (priority == null || task.priority == priority) &&
            (status == null || task.status(now) == status) &&
            (recurring == null || (task.seriesId != null || task.rule != null) == recurring) &&
            (start == null && end == null || inRange(task.scheduled) || inRange(task.due))
    }

    fun order(): Comparator<Task> {
        val dateOrder = compareBy<Task> { it.scheduled ?: it.due ?: LocalDate.MAX }
            .thenBy { if (it.scheduled != null) it.scheduledMinute else it.dueMinute }
        val nameOrder = compareBy<Task, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
        return when (sort) {
            TaskSort.DATE -> dateOrder.then(nameOrder)
            TaskSort.PRIORITY -> compareByDescending<Task> { it.priority }.then(dateOrder).then(nameOrder)
            TaskSort.NAME -> nameOrder
        }
    }
}

@Composable
internal fun FilterPanel(
    filters: TaskFilters,
    categories: List<Category>,
    settings: Settings,
    onDismiss: () -> Unit,
    onApply: (TaskFilters) -> Unit
) {
    var value by rememberSaveable { mutableStateOf(filters) }
    val invalid = value.start?.let { from -> value.end?.isBefore(from) } == true
    TaskPanel(tr("Filters & sorting", "Filter & urutan"), onDismiss, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { value = TaskFilters() }) { Text(tr("Reset", "Atur ulang")) }
            Button(onClick = { onApply(value) }, enabled = !invalid, modifier = Modifier.weight(1f)) {
                Text(tr("Apply", "Terapkan"))
            }
        }
    }) {
        SectionHeading(tr("Sort by", "Urutkan berdasarkan"))
        ChoiceGroup {
            TaskSort.entries.forEach { sort ->
                FilterChip(
                    selected = value.sort == sort, onClick = { value = value.copy(sort = sort) },
                    label = { Text(when (sort) {
                        TaskSort.DATE -> tr("Date", "Tanggal")
                        TaskSort.PRIORITY -> tr("Priority", "Prioritas")
                        TaskSort.NAME -> tr("Name", "Nama")
                    }) }
                )
            }
        }
        SectionHeading(tr("Category", "Kategori"))
        ChoiceGroup {
            categories.forEach { category ->
                val selected = value.categoryId == category.id
                FilterChip(
                    selected = selected,
                    onClick = { value = value.copy(categoryId = if (selected) null else category.id) },
                    leadingIcon = { Icon(category.symbol(), null, Modifier.size(16.dp), tint = Color(category.color)) },
                    label = { Text(category.label()) }
                )
            }
        }
        SectionHeading(tr("Priority", "Prioritas"))
        ChoiceGroup {
            Priority.entries.forEach { priority ->
                val selected = value.priority == priority
                FilterChip(
                    selected = selected,
                    onClick = { value = value.copy(priority = if (selected) null else priority) },
                    label = { Text(priority.label()) }
                )
            }
        }
        SectionHeading(tr("Status", "Status"))
        ChoiceGroup {
            Status.entries.filter { it != Status.TRASH }.forEach { status ->
                val selected = value.status == status
                FilterChip(
                    selected = selected,
                    onClick = { value = value.copy(status = if (selected) null else status) },
                    label = { Text(status.label()) }
                )
            }
        }
        SectionHeading(tr("Recurrence", "Pengulangan"))
        ChoiceGroup {
            listOf(true, false).forEach { repeating ->
                val selected = value.recurring == repeating
                FilterChip(
                    selected = selected,
                    onClick = { value = value.copy(recurring = if (selected) null else repeating) },
                    label = { Text(if (repeating) tr("Repeating", "Berulang") else tr("One-time", "Sekali")) }
                )
            }
        }
        SectionHeading(tr("Scheduled or due", "Jadwal atau tenggat"))
        DateField(tr("From", "Mulai"), value.start, settings) { value = value.copy(start = it) }
        DateField(tr("Through", "Sampai"), value.end, settings) { value = value.copy(end = it) }
        if (invalid) Hint(tr("End date is before start date.", "Tanggal akhir mendahului tanggal awal."), true)
    }
}

@Composable
internal fun ViewPanel(settings: Settings, actions: TaskActions, onDismiss: () -> Unit) {
    var grouping by rememberSaveable { mutableStateOf(settings.grouping) }
    var density by rememberSaveable { mutableStateOf(settings.density) }
    TaskPanel(tr("List layout", "Tampilan daftar"), onDismiss, footer = {
        Button(onClick = {
            actions.settings(settings.copy(grouping = grouping, density = density))
            onDismiss()
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("Apply", "Terapkan")) }
    }) {
        SectionHeading(tr("Group by", "Kelompokkan berdasarkan"), Icons.Rounded.Dashboard)
        ChoiceGroup {
            Grouping.entries.forEach {
                FilterChip(grouping == it, { grouping = it }, label = { Text(it.label()) })
            }
        }
        SectionHeading(tr("Density", "Kepadatan"), Icons.Rounded.ViewAgenda)
        ChoiceGroup {
            Density.entries.forEach {
                FilterChip(density == it, { density = it }, label = { Text(it.label()) })
            }
        }
    }
}
