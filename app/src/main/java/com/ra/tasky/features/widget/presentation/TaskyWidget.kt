package com.ra.tasky.features.widget.presentation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ra.tasky.R
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.model.monthGrid
import com.ra.tasky.features.calendar.model.weekDays
import com.ra.tasky.features.widget.model.WidgetView
import com.ra.tasky.features.widget.service.*
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val small = DpSize(140.dp, 94.dp)
private val medium = DpSize(240.dp, 264.dp)
private val large = DpSize(240.dp, 350.dp)

class TaskyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TaskyWidget()
}

class TaskyWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(small, medium, large))

    override suspend fun provideGlance(context: Context, id: GlanceId): Unit = coroutineScope {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val snapshots = refreshes.map { loadWidgetData(context) }.stateIn(this)
        provideContent {
            val data by snapshots.collectAsState()
            val preferences = currentState<Preferences>()
            val size = LocalSize.current
            val selected = if (size == small) data.today else preferences.selection(data.today)
            val view = remember(data, preferences, selected) {
                WidgetView(data, preferences.options(data.settings), selected)
            }
            view.Content(widgetId, size)
        }
    }
}

@Composable
private fun WidgetView.Content(id: Int, size: DpSize) {
    val image = remember(theme, background, options.opacity, size) {
        ImageProvider(panel(when (size) {
            small -> 140
            medium -> 250
            else -> 320
        }))
    }
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground()
            .background(image, ContentScale.FillBounds).padding(8.dp)
    ) {
        Header(id, size == small)
        if (size != small) Calendar()
        if (size != medium) Tasks(id, size == small, GlanceModifier.fillMaxWidth().defaultWeight())
    }
}

@Composable
private fun WidgetView.Control(icon: Int, label: String, action: Action) {
    Image(
        ImageProvider(icon), label, GlanceModifier.size(34.dp).clickable(action).padding(6.dp),
        colorFilter = ColorFilter.tint(ColorProvider(colors.primary))
    )
}

@Composable
private fun WidgetView.Header(id: Int, compact: Boolean) {
    val ui = data.ui
    val today = ui.tr("Today", "Hari ini")
    val add = ui.open("add", id, selected)
    val calendar = ui.open("calendar", id, selected)
    val title = TextStyle(color = ColorProvider(colors.onBackground), fontWeight = FontWeight.Bold,
        fontSize = (options.textSize + 1).sp)
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (compact) {
            Text(today, GlanceModifier.defaultWeight().clickable(calendar), title, maxLines = 2)
            Control(R.drawable.tasky_widget_add, ui.tr("Add task", "Tambah tugas"), add)
        } else {
            Control(R.drawable.tasky_widget_previous, ui.tr("Previous month", "Bulan sebelumnya"),
                select(selected.minusMonths(1)))
            Text(
                selected.format(DateTimeFormatter.ofPattern("MMM yyyy", locale)),
                GlanceModifier.defaultWeight().clickable(calendar), title.copy(textAlign = TextAlign.Center),
                maxLines = 1
            )
            Control(R.drawable.tasky_widget_next, ui.tr("Next month", "Bulan berikutnya"),
                select(selected.plusMonths(1)))
        }
        Control(R.drawable.tasky_widget_settings, ui.tr("Widget settings", "Pengaturan widget"),
            ui.open("widget", id))
    }
    if (!compact) {
        val label = selected.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        val style = title.copy(color = ColorProvider(colors.primary), fontSize = options.textSize.sp)
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(today, GlanceModifier.clickable(select(data.today)).padding(6.dp), style, maxLines = 1)
            Text(label, GlanceModifier.defaultWeight().clickable(calendar), style.copy(textAlign = TextAlign.End),
                maxLines = 1)
            Control(R.drawable.tasky_widget_add, ui.tr("Add task for $label", "Tambah tugas pada $label"), add)
        }
    }
}

@Composable
private fun WidgetView.Calendar() {
    val mondayFirst = data.settings.mondayFirst
    val labelStyle = TextStyle(ColorProvider(colors.onSurfaceVariant), 11.sp, textAlign = TextAlign.Center)
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth()) {
            weekDays(mondayFirst).forEach {
                Text(it.getDisplayName(java.time.format.TextStyle.SHORT, locale).take(3),
                    GlanceModifier.defaultWeight(), labelStyle, maxLines = 1)
            }
        }
        monthGrid(YearMonth.from(selected), mondayFirst).forEach { week ->
            Row(GlanceModifier.fillMaxWidth().height(26.dp)) {
                week.forEach { day ->
                    val slot = GlanceModifier.defaultWeight().fillMaxHeight()
                    if (day == null) {
                        Spacer(slot)
                    } else {
                        val tasks = onDay(day)
                        val count = tasks.size
                        val done = tasks.count { it.completed }
                        val mark = if (day == selected) data.ui.tr(", selected", ", dipilih") else ""
                        val label = day.format(formatter) + mark +
                            data.ui.tr(", $done of $count completed", ", $done dari $count selesai")
                        Image(ImageProvider(cell(day, tasks)), label, slot.clickable(select(day)), ContentScale.Fit)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetView.Tasks(id: Int, compact: Boolean, modifier: GlanceModifier) {
    val ui = data.ui
    val rows = rows(compact)
    val style = TextStyle(ColorProvider(colors.onBackground), options.textSize.sp)
    if (rows.isEmpty()) {
        Text(ui.tr("Add task", "Tambah tugas"), modifier.clickable(ui.open("add", id, selected)).padding(6.dp),
            style.copy(color = ColorProvider(colors.primary)))
        return
    }
    LazyColumn(modifier) {
        items(rows.size) { index ->
            val task = rows[index]
            val name = task.title
            val label = if (task.completed) ui.tr("Reopen $name", "Buka kembali $name")
                else ui.tr("Complete $name", "Selesaikan $name")
            val icon = if (task.completed) R.drawable.tasky_widget_checked else R.drawable.tasky_widget_unchecked
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Control(icon, label, ui.check(task, id))
                Text(name, GlanceModifier.defaultWeight().clickable(ui.open("detail", id, task = task))
                    .padding(vertical = 7.dp, horizontal = 2.dp), style, maxLines = 2)
            }
        }
    }
}
