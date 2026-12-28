package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.categories.presentation.NewCategory
import com.ra.tasky.features.categories.presentation.symbol
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*

@Composable
fun TaskSheet(
    task: Task,
    isNew: Boolean,
    categories: List<Category>,
    settings: Settings,
    actions: TaskActions,
    onDismiss: () -> Unit
) {
    var draft by rememberSaveable(task.id) { mutableStateOf(task) }
    var future by rememberSaveable(task.id) { mutableStateOf(false) }
    var confirmReopen by rememberSaveable(task.id) { mutableStateOf(false) }
    var submitted by rememberSaveable(task.id) { mutableStateOf(false) }
    var newCategory by rememberSaveable { mutableStateOf(false) }
    val series = task.seriesId != null
    val dateError = scheduleError(draft)
    val repeatError = recurrenceError(draft)
    val error = when {
        draft.title.isBlank() -> tr("Enter a task title.", "Isi judul tugas.")
        categories.none { it.id == draft.categoryId } -> tr("Select a category.", "Pilih kategori.")
        dateError != null -> dateError
        draft.dueMinute == null && draft.reminders.any { it.offset != null } ->
            tr("Set a deadline with a time or remove relative reminders.",
                "Isi tanggal dan jam tenggat atau hapus pengingat relatif.")
        repeatError != null -> repeatError
        draft.steps.any { it.title.isBlank() } -> tr("Name or remove empty steps.", "Isi atau hapus langkah kosong.")
        else -> null
    }

    fun save() {
        actions.save(draft.copy(
            title = draft.title.trim(), notes = draft.notes.trim(),
            steps = draft.steps.map { it.copy(title = it.title.trim()) }
        ), future)
    }

    TaskPanel(
        if (isNew) tr("New task", "Tugas baru") else tr("Edit task", "Edit tugas"),
        onDismiss, confirmDiscard = draft != task,
        footer = {
            if (submitted && error != null) Hint(error, true)
            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                onClick = {
                    submitted = true
                    if (error == null) {
                        if (task.completed && draft.steps.any { !it.done }) confirmReopen = true
                        else save()
                    }
                }
            ) { Text(tr("Save", "Simpan")) }
        }
    ) {
        if (series) {
            SeriesScope(future) {
                future = it
                if (!it) draft = draft.copy(rule = task.rule)
            }
        }
        OutlinedTextField(
            value = draft.title, onValueChange = { draft = draft.copy(title = it) },
            modifier = Modifier.fillMaxWidth(), label = { Text(tr("Title", "Judul")) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            isError = submitted && draft.title.isBlank(), singleLine = true
        )
        if (submitted && draft.title.isBlank()) Hint(tr("Enter a task title.", "Isi judul tugas."), true)
        Column {
            SectionHeading(tr("Category", "Kategori"), Icons.AutoMirrored.Rounded.Label)
            ChoiceGroup {
                categories.forEach { category ->
                    FilterChip(
                        selected = draft.categoryId == category.id,
                        onClick = { draft = draft.copy(categoryId = category.id) },
                        leadingIcon = { Icon(category.symbol(), null, Modifier.size(16.dp), tint = Color(category.color)) },
                        label = { Text(category.label()) }
                    )
                }
                AssistChip(
                    onClick = { newCategory = true }, label = { Text(tr("New category", "Kategori baru")) },
                    leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) }
                )
            }
        }
        Column {
            SectionHeading(tr("Priority", "Prioritas"), Icons.Rounded.Flag)
            ChoiceGroup {
                Priority.entries.forEach { priority ->
                    FilterChip(
                        selected = draft.priority == priority, onClick = { draft = draft.copy(priority = priority) },
                        label = { Text(priority.label()) }
                    )
                }
            }
        }
        HorizontalDivider()
        SectionHeading(tr("Dates & times", "Tanggal & jam"), Icons.Rounded.Schedule)
        DateField(
            tr("Scheduled", "Jadwal pengerjaan"), draft.scheduled, settings, draft.scheduledMinute,
            onTime = { draft = draft.copy(scheduledMinute = it) }
        ) { date ->
            val rule = draft.rule
            val updated = if (rule?.frequency == Frequency.WEEKLY && date != null &&
                (rule.weekdays.isEmpty() || rule.weekdays == setOfNotNull(draft.scheduled?.dayOfWeek?.value))
            ) rule.copy(weekdays = setOf(date.dayOfWeek.value)) else rule
            draft = draft.copy(scheduled = date, scheduledMinute = draft.scheduledMinute.takeIf { date != null }, rule = updated)
        }
        DateField(
            tr("Deadline", "Tenggat"), draft.due, settings, draft.dueMinute,
            onTime = { minute ->
                val offset = settings.reminderOffset
                val reminders = if (isNew && draft.dueMinute == null && minute != null && offset != null &&
                    draft.reminders.none { it.offset == offset }
                ) draft.reminders + Reminder(offset = offset) else draft.reminders
                draft = draft.copy(dueMinute = minute, reminders = reminders)
            }
        ) { date ->
            draft = draft.copy(due = date, dueMinute = draft.dueMinute.takeIf { date != null })
        }
        if (dateError != null) Hint(dateError, true)
        HorizontalDivider()
        val changedDeadline = task.due != draft.due || task.dueMinute != draft.dueMinute
        Reminders(draft, settings, actions, changedDeadline) { draft = draft.copy(reminders = it) }
        HorizontalDivider()
        if (!series || future) {
            RepeatEditor(draft, settings) { draft = draft.copy(rule = it) }
        } else {
            SectionHeading(tr("Repeat", "Pengulangan"), Icons.Rounded.Repeat)
            draft.rule?.let { Text(it.summary()) }
            Hint(tr(
                "Select “This and future occurrences” to change the repeat schedule.",
                "Pilih “Mulai kejadian ini” untuk mengubah pengulangan."
            ))
            if (repeatError != null) Hint(repeatError, true)
        }
        HorizontalDivider()
        ChecklistEditor(draft.steps, submitted) { draft = draft.copy(steps = it) }
        OutlinedTextField(
            value = draft.notes, onValueChange = { draft = draft.copy(notes = it) },
            modifier = Modifier.fillMaxWidth(), minLines = 3,
            label = { Text(tr("Notes (optional)", "Catatan (opsional)")) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }
    if (newCategory) {
        NewCategory(categories, actions, onDismiss = { newCategory = false }) {
            draft = draft.copy(categoryId = it.id)
        }
    }
    if (confirmReopen) {
        ConfirmAction(
            tr("Reopen task?", "Buka kembali tugas?"),
            tr("Saving unfinished steps will reopen this task and update your statistics.",
                "Menyimpan langkah yang belum selesai akan membuka kembali tugas dan memperbarui statistik."),
            tr("Reopen and save", "Buka dan simpan"),
            onCancel = { confirmReopen = false },
            onConfirm = { confirmReopen = false; save() }
        )
    }
}

@Composable
private fun scheduleError(task: Task): String? {
    val scheduled = task.scheduled ?: return null
    val due = task.due ?: return null
    if (scheduled > due || scheduled == due && (task.scheduledMinute ?: 0) > (task.dueMinute ?: 1439)) {
        return tr("Scheduled time is after the deadline.", "Jadwal pengerjaan melewati tenggat.")
    }
    return null
}

@Composable
internal fun SeriesScope(future: Boolean, onSelect: (Boolean) -> Unit) {
    Column {
        Text(tr("Apply to", "Terapkan ke"), style = MaterialTheme.typography.labelLarge)
        ChoiceGroup {
            FilterChip(!future, onClick = { onSelect(false) }, label = { Text(tr("This occurrence", "Kejadian ini")) })
            FilterChip(future, onClick = { onSelect(true) }, label = {
                Text(tr("This and future occurrences", "Mulai kejadian ini"))
            })
        }
    }
}

@Composable
private fun ChecklistEditor(steps: List<Step>, submitted: Boolean, onChange: (List<Step>) -> Unit) {
    SectionHeading(tr("Checklist", "Langkah"), Icons.Rounded.Checklist)
    steps.forEachIndexed { index, step ->
        key(step.id) {
            fun update(value: Step) = onChange(steps.toMutableList().also { it[index] = value })
            val n = index + 1
            val title = tr("Step $n", "Langkah $n")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    step.done, onCheckedChange = { update(step.copy(done = it)) },
                    modifier = Modifier.semantics { contentDescription = title }
                )
                OutlinedTextField(
                    value = step.title, onValueChange = { update(step.copy(title = it)) },
                    label = { Text(title) }, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    isError = submitted && step.title.isBlank(), singleLine = true
                )
                IconButton(onClick = { onChange(steps - step) }) {
                    Icon(Icons.Rounded.Close, tr("Remove step $n", "Hapus langkah $n"))
                }
            }
        }
    }
    TextButton(onClick = { onChange(steps + Step(title = "")) }) {
        Icon(Icons.Rounded.Add, null)
        Text(tr("Add step", "Tambah langkah"))
    }
}
