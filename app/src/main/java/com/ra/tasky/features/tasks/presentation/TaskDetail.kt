package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.categories.presentation.symbol
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*
import java.time.format.TextStyle

@Composable
fun TaskDetail(
    task: Task,
    categories: List<Category>,
    settings: Settings,
    actions: TaskActions,
    onDismiss: () -> Unit
) {
    var trash by rememberSaveable(task.id) { mutableStateOf(false) }
    val status = task.status()
    TaskPanel(
        tr("Task details", "Detail tugas"),
        onDismiss,
        footer = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { trash = true }) {
                    Icon(
                        Icons.Rounded.DeleteOutline, tr("Move to Trash", "Pindahkan ke Sampah"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedButton(onClick = { actions.edit(task) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Edit", "Edit"))
                }
                Button(onClick = { actions.complete(task) }, modifier = Modifier.weight(1.4f)) {
                    Text(if (task.completed) tr("Reopen", "Buka kembali") else tr("Complete", "Selesaikan"))
                }
            }
        }
    ) {
        Text(task.title, style = MaterialTheme.typography.headlineMedium)
        ChoiceGroup {
            categories.find { it.id == task.categoryId }?.let { category ->
                Metadata(category.symbol(), category.label(), iconColor = Color(category.color))
            }
            Metadata(Icons.Rounded.Flag, task.priority.label())
            Metadata(
                if (task.completed) Icons.Rounded.TaskAlt else Icons.Rounded.Schedule, status.label(),
                if (status == Status.OVERDUE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
        task.scheduled?.let {
            Metadata(Icons.Rounded.Event, tr("Scheduled", "Jadwal") + " · " +
                dateAndTime(it, task.scheduledMinute, settings.use24h))
        }
        task.due?.let {
            Metadata(Icons.Rounded.Alarm, tr("Deadline", "Tenggat") + " · " +
                dateAndTime(it, task.dueMinute, settings.use24h))
        }
        task.completedDate?.let {
            Metadata(Icons.Rounded.Done, tr("Completed", "Selesai") + " · " + it.display())
        }
        if (task.notes.isNotBlank()) Text(task.notes)
        if (task.steps.isNotEmpty()) {
            HorizontalDivider()
            SectionHeading(tr("Checklist", "Langkah") + " · ${task.steps.count { it.done }}/${task.steps.size}")
            Column { TaskSteps(task, actions) }
        }
        task.rule?.let { rule ->
            HorizontalDivider()
            SectionHeading(rule.summary(), Icons.Rounded.Repeat)
            val locale = LocalConfiguration.current.locales[0]
            if (rule.frequency == Frequency.WEEKLY) {
                Text(weekDays(settings.mondayFirst).filter { it.value in rule.weekdays }
                    .joinToString(" · ") { it.getDisplayName(TextStyle.SHORT, locale) })
            }
            rule.end?.let { Hint(tr("Until", "Sampai") + " " + it.display()) }
            Hint(tr("If unfinished", "Jika belum selesai") + " · " + rule.policy.label())
        }
        if (task.reminders.isNotEmpty()) {
            HorizontalDivider()
            Reminders(task, settings, actions)
        }
    }
    if (trash) {
        var future by rememberSaveable { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { trash = false },
            title = { Text(tr("Move to Trash?", "Pindahkan ke Sampah?")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr(
                        "“${task.title}” can be restored for 30 days. Its reminders will be canceled.",
                        "“${task.title}” bisa dipulihkan selama 30 hari. Pengingatnya akan dibatalkan."
                    ))
                    if (task.seriesId != null) SeriesScope(future) { future = it }
                }
            },
            confirmButton = {
                TextButton(onClick = { trash = false; actions.trash(task, future) }) {
                    Text(tr("Move to Trash", "Pindahkan ke Sampah"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { trash = false }) { Text(tr("Cancel", "Batal")) } }
        )
    }
}
