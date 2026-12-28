package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ra.tasky.common.utils.fireAt
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.reminders.service.exactAlarmsAllowed
import com.ra.tasky.features.reminders.service.notificationsAllowed
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Reminder
import com.ra.tasky.features.tasks.model.Task
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
internal fun Reminder.summary(use24h: Boolean): String {
    val snooze = snoozedUntil?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime() }
    val time = snooze ?: custom
    if (time == null) return offsetLabel(requireNotNull(offset))
    val date = dateAndTime(time.toLocalDate(), time.toLocalTime().toSecondOfDay() / 60, use24h)
    return if (snooze != null) tr("Snoozed to $date", "Ditunda hingga $date") else date
}

@Composable
private fun ReminderStatus(settings: Settings, actions: TaskActions) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(notificationsAllowed(context, settings)) }
    var exact by remember { mutableStateOf(exactAlarmsAllowed(context)) }
    LifecycleResumeEffect(settings) {
        enabled = notificationsAllowed(context, settings)
        exact = exactAlarmsAllowed(context)
        onPauseOrDispose {}
    }
    if (!enabled || !exact) {
        Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = .09f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Hint(
                    if (!enabled) tr(
                        "Notifications are blocked. Reminders cannot appear until you allow them.",
                        "Notifikasi diblokir. Pengingat tidak akan tampil sampai notifikasi diizinkan."
                    ) else tr(
                        "Exact alarms are off. Reminders may arrive late.",
                        "Alarm presisi nonaktif. Pengingat mungkin terlambat."
                    ),
                    error = true
                )
                TextButton(onClick = { actions.permissions() }) {
                    Text(tr("Notification settings", "Pengaturan notifikasi"))
                }
            }
        }
    } else {
        Hint(tr("Notifications and exact alarms are enabled.", "Notifikasi dan alarm presisi aktif."))
    }
}

@Composable
internal fun Reminders(
    task: Task,
    settings: Settings,
    actions: TaskActions,
    changedDeadline: Boolean = false,
    onChange: ((List<Reminder>) -> Unit)? = null
) {
    val context = LocalContext.current
    val timed = task.dueMinute != null
    SectionHeading(tr("Reminders", "Pengingat"), Icons.Rounded.NotificationsNone)
    if (onChange != null) {
        if (!timed) {
            Hint(
                tr("Set a deadline and time for relative reminders, or choose a custom time.",
                    "Atur tanggal dan jam tenggat untuk pengingat relatif, atau pilih waktu khusus."),
                error = task.reminders.any { it.offset != null }
            )
        }
        ChoiceGroup {
            if (timed) {
                listOf(1440, 60, 15, 0).forEach { minutes ->
                    val current = task.reminders.find { it.offset == minutes }
                    FilterChip(
                        selected = current != null, onClick = {
                            onChange(if (current != null) task.reminders - current else task.reminders + Reminder(offset = minutes))
                        },
                        label = { Text(offsetLabel(minutes)) },
                        leadingIcon = if (current == null) null else {
                            { Icon(Icons.Rounded.Done, null, Modifier.size(16.dp)) }
                        }
                    )
                }
            }
            AssistChip(
                onClick = {
                    context.chooseDate(task.due ?: task.scheduled, settings.mondayFirst) { day ->
                        context.chooseTime(task.dueMinute ?: task.scheduledMinute, settings.use24h) { minute ->
                            val custom = day.atStartOfDay().plusMinutes(minute.toLong())
                            if (task.reminders.none { it.custom == custom }) {
                                onChange(task.reminders + Reminder(custom = custom))
                            }
                        }
                    }
                },
                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                label = { Text(tr("Custom time", "Waktu khusus")) }
            )
        }
    }
    if (task.rule != null && task.reminders.any { it.custom != null }) {
        Hint(tr("Custom times apply to this occurrence only.", "Waktu khusus hanya berlaku untuk kejadian ini."))
    }
    task.reminders.forEach { spec ->
        val reminder = if (changedDeadline && spec.offset != null) {
            spec.copy(deliveredFor = null, snoozedUntil = null)
        } else spec
        val time = fireAt(task, reminder)?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()
        }
        val label = reminder.summary(settings.use24h)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                if (time != null && reminder.offset != null && reminder.snoozedUntil == null) {
                    Hint(dateAndTime(time.toLocalDate(), time.toLocalTime().toSecondOfDay() / 60, settings.use24h))
                }
                if (onChange == null && !task.active) Hint(tr("Inactive", "Nonaktif"))
                else if (reminder.deliveredFor != null) Hint(tr("Delivered", "Terkirim"))
                else if (time != null && time <= LocalDateTime.now()) {
                    Hint(tr("Time has passed", "Waktu sudah lewat"), error = true)
                }
            }
            if (onChange != null) {
                IconButton(onClick = { onChange(task.reminders - spec) }) {
                    Icon(Icons.Rounded.Close, tr("Remove reminder", "Hapus pengingat") + " · " + label)
                }
            }
        }
    }
    if (task.reminders.isNotEmpty()) ReminderStatus(settings, actions)
}
