package com.ra.tasky.features.tasks.presentation

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.clockText
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.settings.model.Settings
import java.time.LocalDate
import java.time.LocalTime
import java.util.Calendar

internal fun Context.chooseDate(
    day: LocalDate?,
    mondayFirst: Boolean,
    minimum: LocalDate? = null,
    onPick: (LocalDate) -> Unit
) {
    val start = day ?: LocalDate.now()
    DatePickerDialog(this, { _, year, month, date -> onPick(LocalDate.of(year, month + 1, date)) },
        start.year, start.monthValue - 1, start.dayOfMonth).apply {
        datePicker.firstDayOfWeek = if (mondayFirst) Calendar.MONDAY else Calendar.SUNDAY
        if (minimum != null) {
            datePicker.minDate = minimum.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        show()
    }
}

internal fun Context.chooseTime(
    minute: Int?,
    use24h: Boolean,
    onPick: (Int) -> Unit
) {
    val start = minute ?: LocalTime.now().toSecondOfDay() / 60
    TimePickerDialog(this, { _, h, m -> onPick(h * 60 + m) }, start / 60, start % 60, use24h).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskPanel(
    title: String,
    onDismiss: () -> Unit,
    confirmDiscard: Boolean = false,
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val dirty by rememberUpdatedState(confirmDiscard)
    var discarding by rememberSaveable { mutableStateOf(false) }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = {
        if (it == SheetValue.Hidden && dirty) {
            discarding = true
            false
        } else true
    })
    ModalBottomSheet(
        onDismissRequest = { if (dirty) discarding = true else onDismiss() },
        sheetState = state,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { if (dirty) discarding = true else onDismiss() }) {
                    Icon(Icons.Rounded.Close, tr("Close", "Tutup"))
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
            footer()
            Spacer(Modifier.height(12.dp))
        }
    }
    if (discarding) {
        ConfirmAction(
            tr("Discard changes?", "Buang perubahan?"),
            tr("Your edits will be lost.", "Perubahan belum disimpan."),
            tr("Discard", "Buang"),
            onCancel = { discarding = false },
            onConfirm = onDismiss
        )
    }
}

@Composable
internal fun ConfirmAction(
    title: String,
    message: String,
    confirm: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(message, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(tr("Cancel", "Batal")) } }
    )
}

@Composable
internal fun SectionHeading(title: String, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun Hint(text: String, error: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun ChoiceGroup(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.Center,
        content = content
    )
}

@Composable
internal fun DateField(
    label: String,
    date: LocalDate?,
    settings: Settings,
    minute: Int? = null,
    onTime: ((Int?) -> Unit)? = null,
    onDate: (LocalDate?) -> Unit
) {
    val context = LocalContext.current
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceGroup {
            InputChip(
                selected = date != null,
                onClick = { context.chooseDate(date, settings.mondayFirst, onPick = onDate) },
                label = { Text(date?.display() ?: tr("Select date", "Pilih tanggal")) },
                leadingIcon = { Icon(Icons.Rounded.CalendarToday, null, Modifier.size(16.dp)) }
            )
            if (date != null && onTime != null) {
                InputChip(
                    selected = minute != null,
                    onClick = { context.chooseTime(minute, settings.use24h, onTime) },
                    label = { Text(if (minute == null) tr("Add time", "Pilih jam") else clockText(minute, settings.use24h)) },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, null, Modifier.size(16.dp)) }
                )
                if (minute != null) {
                    TextButton(onClick = { onTime(null) }) { Text(tr("Clear time", "Hapus jam")) }
                }
            }
            if (date != null) {
                IconButton(onClick = { onDate(null) }) {
                    Icon(Icons.Rounded.Close, tr("Clear date", "Hapus tanggal") + " · " + label)
                }
            }
        }
    }
}

@Composable
internal fun AddTaskButton(modifier: Modifier, add: () -> Unit) {
    FloatingActionButton(
        onClick = add, modifier = modifier.padding(20.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) { Icon(Icons.Rounded.Add, tr("Add task", "Tambah tugas"), Modifier.size(30.dp)) }
}

@Composable
internal fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    action: String? = null,
    onClick: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = .12f)
        ) {
            Icon(icon, null, Modifier.padding(18.dp).size(32.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            message, style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (action != null) {
            OutlinedButton(onClick = onClick) { Text(action) }
        }
    }
}
