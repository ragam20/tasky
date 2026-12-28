package com.ra.tasky.features.tasks.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.ra.tasky.common.utils.clockText
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.settings.model.Density
import com.ra.tasky.features.settings.model.Grouping
import com.ra.tasky.features.tasks.model.Frequency
import com.ra.tasky.features.tasks.model.Policy
import com.ra.tasky.features.tasks.model.Priority
import com.ra.tasky.features.tasks.model.Rule
import com.ra.tasky.features.tasks.model.Status
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun Priority.label(): String = when (this) {
    Priority.NONE -> tr("None", "Tanpa prioritas")
    Priority.LOW -> tr("Low", "Rendah")
    Priority.MEDIUM -> tr("Medium", "Sedang")
    Priority.HIGH -> tr("High", "Tinggi")
    Priority.URGENT -> tr("Urgent", "Mendesak")
}

@Composable
fun Policy.label(): String = when (this) {
    Policy.KEEP -> tr("Keep open", "Biarkan terbuka")
    Policy.MISS -> tr("Mark missed", "Tandai terlewat")
    Policy.WAIT -> tr("Wait for completion", "Tunggu selesai")
}

@Composable
fun Grouping.label(): String = when (this) {
    Grouping.STATUS -> tr("Status", "Status")
    Grouping.TIME -> tr("Time", "Waktu")
    Grouping.PRIORITY -> tr("Priority", "Prioritas")
    Grouping.CATEGORY -> tr("Category", "Kategori")
}

@Composable
fun Density.label(): String = when (this) {
    Density.COMPACT -> tr("Compact", "Ringkas")
    Density.STANDARD -> tr("Standard", "Standar")
    Density.DETAILED -> tr("Detailed", "Rinci")
}

@Composable
internal fun Status.label(): String = when (this) {
    Status.TRASH -> tr("Trash", "Sampah")
    Status.COMPLETED -> tr("Completed", "Selesai")
    Status.MISSED -> tr("Missed", "Terlewat")
    Status.OVERDUE -> tr("Overdue", "Terlambat")
    Status.PENDING -> tr("Pending", "Tertunda")
}

@Composable
internal fun Frequency.label(): String = when (this) {
    Frequency.DAILY -> tr("Daily", "Harian")
    Frequency.WEEKLY -> tr("Weekly", "Mingguan")
    Frequency.MONTHLY -> tr("Monthly", "Bulanan")
}

@Composable
internal fun Rule.summary(): String {
    if (interval == 1) return frequency.label()
    return when (frequency) {
        Frequency.DAILY -> tr("Every $interval days", "Setiap $interval hari")
        Frequency.WEEKLY -> tr("Every $interval weeks", "Setiap $interval minggu")
        Frequency.MONTHLY -> tr("Every $interval months", "Setiap $interval bulan")
    }
}

@Composable
fun offsetLabel(minutes: Int): String = when (minutes) {
    0 -> tr("At deadline", "Saat tenggat")
    60 -> tr("1 hour before", "1 jam sebelumnya")
    1440 -> tr("1 day before", "1 hari sebelumnya")
    else -> tr("$minutes min before", "$minutes menit sebelumnya")
}

@Composable
internal fun LocalDate.display(pattern: String = "d MMM yyyy"): String =
    format(DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]))

@Composable
internal fun dateAndTime(day: LocalDate, minute: Int?, use24h: Boolean): String =
    day.display() + if (minute == null) "" else " · " + clockText(minute, use24h)
