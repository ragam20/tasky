package com.ra.tasky.features.tasks.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.clockText
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.categories.presentation.symbol
import com.ra.tasky.features.settings.model.Density
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
internal fun TaskRow(
    task: Task,
    category: Category?,
    settings: Settings,
    now: LocalDateTime,
    actions: TaskActions
) {
    val colors = MaterialTheme.colorScheme
    val status = task.status(now)
    val compact = settings.density == Density.COMPACT
    var expanded by rememberSaveable(task.id) { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.surface.copy(alpha = .97f),
        border = BorderStroke(1.dp, colors.onSurface.copy(alpha = .07f))
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(
                    onClickLabel = tr("View details", "Lihat detail")
                ) { actions.detail(task) }.padding(4.dp),
                verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top
            ) {
                TaskCheck(task, actions)
                Column(
                    Modifier.weight(1f).padding(top = 12.dp, bottom = if (compact) 12.dp else 10.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        task.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (task.completed) colors.onSurfaceVariant else colors.onSurface
                    )
                    if (!compact) TaskMetadata(task, status, category, settings, now.toLocalDate())
                }
                if (!compact && task.steps.isNotEmpty()) {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            if (expanded) tr("Hide checklist", "Sembunyikan langkah")
                            else tr("Show checklist", "Tampilkan langkah")
                        )
                    }
                }
            }
            if (!compact && task.steps.isNotEmpty()) {
                val checklist = @Composable {
                    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 8.dp)) {
                        HorizontalDivider(color = colors.onSurface.copy(alpha = .1f))
                        TaskSteps(task, actions)
                    }
                }
                if (settings.motion == Motion.MINIMAL) {
                    if (expanded) checklist()
                } else {
                    AnimatedVisibility(visible = expanded) { checklist() }
                }
            }
        }
    }
}

@Composable
internal fun TaskCheck(task: Task, actions: TaskActions) {
    val description = if (task.completed) tr("Reopen ${task.title}", "Buka kembali ${task.title}")
        else tr("Complete ${task.title}", "Selesaikan ${task.title}")
    Checkbox(
        checked = task.completed, onCheckedChange = { actions.complete(task) },
        modifier = Modifier.semantics { contentDescription = description }
    )
}

@Composable
internal fun TaskSteps(task: Task, actions: TaskActions) {
    task.steps.forEach { step ->
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = step.done, role = Role.Checkbox, onValueChange = { actions.step(task, step) }
            ).heightIn(min = 48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(checked = step.done, onCheckedChange = null)
            Text(
                step.title, textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TaskMetadata(
    task: Task,
    status: Status,
    category: Category?,
    settings: Settings,
    today: LocalDate
) {
    val colors = MaterialTheme.colorScheme
    val overdue = status == Status.OVERDUE
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (task.due != null) {
            val due = if (overdue) tr("Overdue", "Terlambat") else tr("Due", "Tenggat")
            Metadata(
                Icons.Rounded.Alarm, "$due " + dateCaption(task.due, task.dueMinute, settings.use24h, today),
                if (overdue) colors.error else colors.onSurfaceVariant
            )
        }
        if (status == Status.MISSED) Metadata(Icons.Rounded.ErrorOutline, status.label(), colors.error)
        if (task.scheduled != null) {
            Metadata(Icons.Rounded.Event, dateCaption(task.scheduled, task.scheduledMinute, settings.use24h, today))
        }
        if (category != null) Metadata(category.symbol(), category.label(), iconColor = Color(category.color))
        if (task.priority != Priority.NONE) {
            Metadata(
                Icons.Rounded.Flag, task.priority.label(),
                if (task.priority == Priority.URGENT) colors.error else colors.onSurfaceVariant
            )
        }
        if (task.steps.isNotEmpty()) {
            Metadata(Icons.Rounded.Checklist, "${task.steps.count { it.done }}/${task.steps.size}")
        }
        task.rule?.let { Metadata(Icons.Rounded.Repeat, it.summary()) }
    }
    if (settings.density == Density.DETAILED) {
        if (task.notes.isNotBlank()) {
            Text(
                task.notes, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
            )
        }
        task.reminders.firstOrNull()?.let { first ->
            val more = if (task.reminders.size == 1) "" else "  +${task.reminders.size - 1}"
            Metadata(Icons.Rounded.NotificationsNone, first.summary(settings.use24h) + more)
        }
    }
}

@Composable
private fun dateCaption(day: LocalDate, minute: Int?, use24h: Boolean, today: LocalDate): String {
    val date = when {
        day == today -> tr("Today", "Hari ini")
        day.year == today.year -> day.display("d MMM")
        else -> day.display()
    }
    return if (minute == null) date else date + " " + clockText(minute, use24h)
}

@Composable
internal fun Metadata(
    icon: ImageVector,
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor: Color = color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = iconColor)
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}
