package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*
import com.ra.tasky.features.tasks.service.nextSlot
import java.time.format.TextStyle

@Composable
internal fun recurrenceError(task: Task): String? {
    val rule = task.rule ?: return null
    return when {
        task.scheduled == null -> tr(
            "Select a scheduled date for the first occurrence.",
            "Pilih tanggal pengerjaan untuk kejadian pertama."
        )
        rule.interval < 1 -> tr("Enter an interval of at least 1.", "Isi interval minimal 1.")
        rule.frequency == Frequency.WEEKLY && rule.weekdays.isEmpty() ->
            tr("Select at least one weekday.", "Pilih minimal satu hari.")
        rule.end != null && rule.end < task.scheduled ->
            tr("End date is before the first occurrence.", "Tanggal akhir mendahului kejadian pertama.")
        else -> null
    }
}

@Composable
internal fun RepeatEditor(task: Task, settings: Settings, onChange: (Rule?) -> Unit) {
    val rule = task.rule
    val locale = LocalConfiguration.current.locales[0]
    SectionHeading(tr("Repeat", "Pengulangan"), Icons.Rounded.Repeat)
    ChoiceGroup {
        FilterChip(
            selected = rule == null, onClick = { onChange(null) },
            label = { Text(tr("Never", "Tidak pernah")) }
        )
        Frequency.entries.forEach { frequency ->
            FilterChip(
                selected = rule?.frequency == frequency,
                onClick = {
                    val weekdays = if (frequency == Frequency.WEEKLY) {
                        rule?.weekdays.orEmpty().ifEmpty { setOfNotNull(task.scheduled?.dayOfWeek?.value) }
                    } else emptySet()
                    onChange((rule ?: Rule(policy = settings.policy)).copy(frequency = frequency, weekdays = weekdays))
                },
                label = { Text(frequency.label()) }
            )
        }
    }
    if (rule == null) return
    OutlinedTextField(
        value = if (rule.interval == 0) "" else rule.interval.toString(),
        onValueChange = {
            if (it.length <= 4 && it.all(Char::isDigit)) onChange(rule.copy(interval = it.toIntOrNull() ?: 0))
        },
        modifier = Modifier.fillMaxWidth(), singleLine = true, isError = rule.interval < 1,
        label = { Text(tr("Every", "Setiap")) },
        suffix = {
            Text(when (rule.frequency) {
                Frequency.DAILY -> tr(if (rule.interval == 1) "day" else "days", "hari")
                Frequency.WEEKLY -> tr(if (rule.interval == 1) "week" else "weeks", "minggu")
                Frequency.MONTHLY -> tr(if (rule.interval == 1) "month" else "months", "bulan")
            })
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
    if (rule.frequency == Frequency.WEEKLY) {
        ChoiceGroup {
            weekDays(settings.mondayFirst).forEach { day ->
                val selected = day.value in rule.weekdays
                FilterChip(
                    selected = selected,
                    onClick = {
                        val days = if (selected) rule.weekdays - day.value else rule.weekdays + day.value
                        onChange(rule.copy(weekdays = days))
                    },
                    label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) }
                )
            }
        }
    }
    DateField(tr("Ends on (optional)", "Berakhir pada (opsional)"), rule.end, settings) {
        onChange(rule.copy(end = it))
    }
    Text(tr("If unfinished", "Jika belum selesai"), style = MaterialTheme.typography.labelLarge)
    ChoiceGroup {
        Policy.entries.forEach { policy ->
            FilterChip(
                selected = rule.policy == policy, onClick = { onChange(rule.copy(policy = policy)) },
                label = { Text(policy.label()) }
            )
        }
    }
    Hint(when (rule.policy) {
        Policy.KEEP -> tr("Keep unfinished occurrences when new ones start.",
            "Pertahankan kejadian yang belum selesai saat kejadian baru dimulai.")
        Policy.MISS -> tr("Mark unfinished tasks as missed when the next occurrence starts.",
            "Tandai tugas yang belum selesai sebagai terlewat saat kejadian berikutnya dimulai.")
        Policy.WAIT -> tr("The next occurrence appears only after you complete the current one.",
            "Kejadian berikutnya muncul setelah kejadian saat ini selesai.")
    })
    val error = recurrenceError(task)
    if (error != null) Hint(error, true)
    else RepeatPreview(task)
}

@Composable
internal fun RepeatPreview(task: Task) {
    val anchor = task.scheduled ?: return
    val rule = task.rule ?: return
    if (rule.policy == Policy.WAIT) return
    val dates = generateSequence(anchor) { nextSlot(anchor, rule, it) }.drop(1).take(3).toList()
    if (dates.isEmpty()) return
    val preview = dates.map { it.display() }.joinToString("  ·  ")
    Hint(tr("Next dates", "Tanggal berikutnya") + "  " + preview)
    if (rule.policy == Policy.MISS && task.due != null && task.due >= dates.first()) {
        Hint(tr(
            "The next occurrence starts before this deadline. An unfinished task may be marked missed early.",
            "Kejadian berikutnya dimulai sebelum tenggat. Tugas bisa ditandai terlewat lebih awal."
        ), error = true)
    }
}
