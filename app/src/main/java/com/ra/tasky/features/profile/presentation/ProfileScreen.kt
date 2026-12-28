package com.ra.tasky.features.profile.presentation

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.statistics.presentation.Heatmap
import com.ra.tasky.features.statistics.service.Statistics
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.tasks.presentation.display
import java.time.LocalDateTime
import java.time.format.TextStyle

@Composable
fun ProfileScreen(
    tasks: List<Task>,
    categories: List<Category>,
    settings: Settings,
    now: LocalDateTime,
    onSave: (Settings) -> Unit,
    onSettings: () -> Unit,
    onTask: (Task) -> Unit
) {
    val stats = remember(tasks, now) { Statistics(tasks, now) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var year by rememberSaveable { mutableIntStateOf(now.year) }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Profile", "Profil"), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            FilledTonalIconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Settings, tr("Settings", "Pengaturan"))
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button) { editing = true }.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(settings.avatar, 64.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val name = settings.name.ifBlank { tr("My profile", "Profil saya") }
                Text(name, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Edit, null, tint = colors.primary, modifier = Modifier.size(15.dp))
                    Text(tr("Edit profile", "Edit profil"), color = colors.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Panel {
            Text(tr("All time", "Sepanjang waktu"), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile(Modifier.weight(1f), Icons.Rounded.CheckCircle, colors.primary,
                    stats.completed.toString(), tr("Completed", "Selesai"))
                MetricTile(Modifier.weight(1f), Icons.Rounded.LocalFireDepartment, colors.tertiary,
                    stats.currentStreak.toString(), tr("Current streak", "Hari beruntun"))
                MetricTile(Modifier.weight(1f), Icons.Rounded.DonutLarge, colors.secondary,
                    stats.rate.label, tr("Completion rate", "Tingkat penyelesaian"))
            }
            if (stats.completed == 0) {
                Text(
                    tr("Complete your first task to start tracking activity.", "Selesaikan tugas pertama untuk mulai mencatat aktivitas."),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                )
            }
        }
        Panel { Heatmap(stats, settings.mondayFirst, year, { year = it }, onTask) }
        val motion = if (settings.motion == Motion.MINIMAL) Modifier else Modifier.animateContentSize(tween(225))
        Surface(
            Modifier.fillMaxWidth().then(motion), shape = MaterialTheme.shapes.large, color = colors.surface
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = !expanded }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.BarChart, null, tint = colors.primary)
                    Text(tr("Detailed statistics", "Rincian statistik"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        if (expanded) tr("Collapse", "Ciutkan") else tr("Expand", "Perluas")
                    )
                }
                if (expanded) {
                    Column(
                        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Details(stats, categories)
                        HorizontalDivider()
                        Trends(stats, year, settings.mondayFirst)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    if (editing) EditIdentity(settings, onSave) { editing = false }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun MetricTile(modifier: Modifier, icon: ImageVector, color: Color, value: String, title: String) {
    Column(
        modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = color)
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center)
    }
}

@Composable
private fun DetailLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Details(stats: Statistics, categories: List<Category>) {
    val locale = LocalConfiguration.current.locales[0]
    DetailLine(tr("Pending", "Tertunda"), stats.pending.toString())
    DetailLine(tr("Overdue", "Terlambat"), stats.overdue.toString())
    DetailLine(tr("Longest streak", "Rekor hari beruntun"), stats.longestStreak.toString())
    val fraction = if (stats.rate.planned == 0) "—" else "${stats.rate.onTime}/${stats.rate.planned}"
    DetailLine(tr("Completed on time", "Selesai tepat waktu"), fraction)
    Text(
        tr("Counts tasks scheduled through today and completed by the planned date.",
            "Menghitung tugas terjadwal hingga hari ini yang selesai paling lambat pada tanggal rencana."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    HorizontalDivider()
    Text(tr("Most productive days", "Hari paling produktif"), style = MaterialTheme.typography.titleMedium)
    if (stats.bestDays.isEmpty()) Text("—")
    stats.bestDays.forEach { day ->
        DetailLine(day.getDisplayName(TextStyle.FULL, locale), stats.weekdays.getValue(day).toString())
    }
    HorizontalDivider()
    Text(tr("Completed by category", "Selesai per kategori"), style = MaterialTheme.typography.titleMedium)
    if (stats.categories.isEmpty()) Text("—")
    stats.categories.toList().sortedByDescending { it.second }.forEach { (id, count) ->
        val category = categories.find { it.id == id }
        val color = category?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
        val label = category?.label() ?: tr("Other", "Lainnya")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DetailLine(label, "$count")
            Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Spacer(Modifier.fillMaxWidth(count.toFloat() / stats.completed).fillMaxHeight().background(color, CircleShape))
            }
        }
    }
}

@Composable
private fun Trends(stats: Statistics, year: Int, mondayFirst: Boolean) {
    var weekly by rememberSaveable { mutableStateOf(false) }
    Text(tr("Completion trend · $year", "Tren penyelesaian · $year"), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!weekly, { weekly = false }, { Text(tr("Monthly", "Bulanan")) })
        FilterChip(weekly, { weekly = true }, { Text(tr("Weekly", "Mingguan")) })
    }
    val values = remember(stats, year, weekly, mondayFirst) {
        stats.trend(year, weekly, weekDays(mondayFirst).first()).toList()
    }
    val max = values.maxOfOrNull { it.second } ?: 0
    if (values.isEmpty()) {
        Text(tr("Future dates", "Tanggal mendatang"))
        return
    }
    key(weekly, year) {
        LazyRow(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
            state = rememberLazyListState((values.size - 4).coerceAtLeast(0))
        ) {
            items(values.size) { i ->
                val (date, count) = values[i]
                val bar = if (max == 0) 0f else count.toFloat() / max
                Column(
                    Modifier.widthIn(min = 42.dp).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("$count", style = MaterialTheme.typography.labelLarge)
                    Box(
                        Modifier.width(18.dp).height(95.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Spacer(Modifier.fillMaxWidth().fillMaxHeight(bar).background(MaterialTheme.colorScheme.primary, CircleShape))
                    }
                    Text(date.display(if (weekly) "d MMM" else "MMM"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
