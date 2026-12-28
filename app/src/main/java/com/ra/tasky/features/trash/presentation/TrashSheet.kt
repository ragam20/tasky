package com.ra.tasky.features.trash.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.tasks.presentation.*
import com.ra.tasky.features.tasks.service.TRASH_TTL
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun TrashSheet(tasks: List<Task>, now: LocalDateTime, actions: TaskActions, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val current = now.atZone(zone).toInstant().toEpochMilli()
    val deleted = tasks.filter { it.deletedAt != null && it.deletedAt + TRASH_TTL > current }
        .sortedByDescending { it.deletedAt }
    var removing by rememberSaveable { mutableStateOf<Task?>(null) }
    TaskPanel(tr("Trash", "Sampah"), onDismiss) {
        Hint(tr(
            "Tasks are permanently deleted after 30 days and can no longer be restored.",
            "Tugas dihapus permanen setelah 30 hari dan tidak bisa dipulihkan lagi."
        ))
        if (deleted.isEmpty()) {
            EmptyState(
                Icons.Rounded.DeleteOutline, tr("Trash is empty", "Sampah kosong"),
                tr("Deleted tasks will appear here.", "Tugas yang dihapus akan muncul di sini.")
            )
        }
        deleted.forEach { task ->
            val remaining = Duration.ofMillis(task.deletedAt!! + TRASH_TTL - current)
            val days = remaining.toDays()
            val hours = remaining.toHours()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.bodyLarge)
                    (task.scheduled ?: task.due)?.let { Hint(it.display()) }
                    Hint(when {
                        days == 1L -> tr("1 day left", "Sisa 1 hari")
                        days > 0 -> tr("$days days left", "Sisa $days hari")
                        hours > 0 -> tr("$hours h left", "Sisa $hours jam")
                        else -> tr("Less than 1 hour left", "Kurang dari 1 jam lagi")
                    })
                }
                TextButton(onClick = { actions.restore(task) }) { Text(tr("Restore", "Pulihkan")) }
                IconButton(onClick = { removing = task }) {
                    Icon(
                        Icons.Rounded.DeleteForever,
                        tr("Delete permanently", "Hapus permanen") + " · " + task.title,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
    removing?.let { task ->
        ConfirmAction(
            tr("Delete permanently?", "Hapus permanen?"),
            tr("“${task.title}” and its checklist cannot be recovered.",
                "“${task.title}” dan daftar langkahnya tidak akan bisa dipulihkan."),
            tr("Delete permanently", "Hapus permanen"),
            onCancel = { removing = null },
            onConfirm = {
                removing = null
                actions.purge(task)
            }
        )
    }
}
