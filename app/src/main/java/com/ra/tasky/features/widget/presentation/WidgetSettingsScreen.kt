package com.ra.tasky.features.widget.presentation

import android.appwidget.AppWidgetManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.appearance.presentation.backgroundName
import com.ra.tasky.features.appearance.presentation.themeName
import com.ra.tasky.features.calendar.model.monthGrid
import com.ra.tasky.features.settings.model.Indicator
import com.ra.tasky.features.settings.model.Theme
import com.ra.tasky.features.widget.model.WidgetData
import com.ra.tasky.features.widget.model.WidgetOptions
import com.ra.tasky.features.widget.model.WidgetView
import com.ra.tasky.features.widget.service.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun WidgetSettingsScreen(widgetId: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { AppWidgetManager.getInstance(context) }
    val missing = tr("This widget was removed", "Widget ini sudah dihapus")
    var options by rememberSaveable(widgetId) { mutableStateOf<WidgetOptions?>(null) }
    val input by produceState<Pair<WidgetData, LocalDate>?>(null, widgetId) {
        if (manager.getAppWidgetInfo(widgetId) == null) {
            Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
            onBack()
            return@produceState
        }
        val id = GlanceAppWidgetManager(context).getGlanceIdBy(widgetId)
        val state = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val data = loadWidgetData(context)
        if (options == null) options = state.options(data.settings)
        value = data to state.selection(data.today)
    }
    val (data, day) = input ?: return
    val draft = options ?: return
    val view = remember(data, draft, day) { WidgetView(data, draft, day) }
    var saving by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali")) }
            Text(tr("Widget settings", "Pengaturan widget"), Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge)
            Button(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    if (manager.getAppWidgetInfo(widgetId) != null) {
                        saveOptions(context, GlanceAppWidgetManager(context).getGlanceIdBy(widgetId), draft)
                    } else {
                        Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
                    }
                    onBack()
                }
            }) { Text(tr("Save", "Simpan")) }
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Preview(view)
            Text(tr("Theme", "Tema"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(draft.theme == null, { options = draft.copy(theme = null) },
                    { Text(tr("Follow app", "Ikuti aplikasi")) })
                Theme.entries.forEach { theme ->
                    FilterChip(draft.theme == theme, { options = draft.copy(theme = theme) }, { Text(themeName(theme)) })
                }
            }
            if (draft.theme != null) {
                Text(tr("Background", "Latar"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(5) { index ->
                        FilterChip(view.background == index, {
                            options = draft.copy(backgrounds = draft.backgrounds + (view.theme to index))
                        }, { Text(backgroundName(view.theme, index)) })
                    }
                }
            }
            Text(tr("Opacity · ${draft.opacity}%", "Opasitas · ${draft.opacity}%"))
            Slider(draft.opacity.toFloat(), { options = draft.copy(opacity = it.roundToInt()) }, valueRange = 75f..100f, steps = 4)
            Text(tr("Text size · ${draft.textSize} sp", "Ukuran teks · ${draft.textSize} sp"))
            Slider(draft.textSize.toFloat(), { options = draft.copy(textSize = it.roundToInt()) }, valueRange = 12f..18f, steps = 5)
            Text(tr("Calendar indicators", "Indikator kalender"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Indicator.entries.forEach { indicator ->
                    FilterChip(draft.indicator == indicator, { options = draft.copy(indicator = indicator) }, {
                        Text(when (indicator) {
                            Indicator.DOTS -> tr("Category dots", "Titik kategori")
                            Indicator.COUNT -> tr("Task count", "Jumlah tugas")
                            Indicator.PROGRESS -> tr("Progress rings", "Lingkar progres")
                        })
                    })
                }
            }
            Text(tr("Category", "Kategori"), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(draft.categoryId == null, { options = draft.copy(categoryId = null) },
                    { Text(tr("All", "Semua")) })
                data.categories.forEach { category ->
                    FilterChip(draft.categoryId == category.id, { options = draft.copy(categoryId = category.id) },
                        { Text(category.label()) })
                }
            }
            Row(
                Modifier.fillMaxWidth().toggleable(draft.showCompleted, role = Role.Switch) {
                    options = draft.copy(showCompleted = it)
                }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Show completed in list", "Tampilkan tugas selesai di daftar"), Modifier.weight(1f))
                Switch(draft.showCompleted, null)
            }
        }
    }
}

@Composable
private fun Preview(view: WidgetView) {
    val colors = view.colors
    val image = remember(view.theme, view.background, view.options.opacity) { view.panel(124).asImageBitmap() }
    val week = monthGrid(YearMonth.from(view.selected), view.data.settings.mondayFirst).first { view.selected in it }
    val tasks = view.rows(small = false).take(2)
    val size = view.options.textSize.sp
    Box(Modifier.fillMaxWidth()) {
        Image(image, null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(view.selected.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", view.locale)),
                    Modifier.weight(1f), color = colors.onBackground, fontSize = size,
                    style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.Add, null, tint = colors.primary)
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Rounded.Settings, null, tint = colors.primary)
            }
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val slot = Modifier.weight(1f).height(32.dp)
                    if (day == null) Spacer(slot) else {
                        val cell = remember(view, day) { view.cell(day, view.onDay(day)).asImageBitmap() }
                        Image(cell, day.toString(), slot)
                    }
                }
            }
            if (tasks.isEmpty()) Text(tr("Add task", "Tambah tugas"), color = colors.primary, fontSize = size)
            tasks.forEach { task ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(task.title, color = colors.onBackground, fontSize = size, maxLines = 2)
                }
            }
        }
    }
}
