package com.ra.tasky.features.widget.service

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.ra.tasky.common.utils.localized
import com.ra.tasky.core.di.graph
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.widget.model.WidgetData
import com.ra.tasky.features.widget.model.WidgetOptions
import com.ra.tasky.features.widget.presentation.TaskyWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

// updateAll starts inactive sessions. The flow also refreshes already running compositions.
internal val refreshes = MutableStateFlow(0L)

suspend fun updateWidgets(context: Context) {
    refreshes.value = System.nanoTime()
    TaskyWidget().updateAll(context)
}

internal suspend fun loadWidgetData(context: Context): WidgetData {
    val settings = context.graph.settings.first()
    val tasks = context.graph.taskService
    return WidgetData(localized(context, settings), LocalDate.now(), settings, tasks.categories(), tasks.snapshot())
}

// Glance removes these preferences automatically when the launcher deletes an instance.
private val selectedKey = longPreferencesKey("day")
private val optionsKey = stringPreferencesKey("options")

internal fun Preferences.selection(today: LocalDate): LocalDate =
    this[selectedKey]?.let { LocalDate.ofEpochDay(it) } ?: today

internal fun Preferences.options(settings: Settings): WidgetOptions =
    this[optionsKey]?.let { Json.decodeFromString<WidgetOptions>(it) }
        ?: WidgetOptions(settings.widgetTheme, settings.backgrounds, settings.indicator)

internal suspend fun selectDate(context: Context, id: GlanceId, day: LocalDate) {
    val today = LocalDate.now()
    var changedMonth = false
    updateAppWidgetState(context, id) {
        changedMonth = YearMonth.from(it.selection(today)) != YearMonth.from(day)
        if (day == today) it.remove(selectedKey) else it[selectedKey] = day.toEpochDay()
    }
    if (changedMonth) {
        context.graph.refresh(day.withDayOfMonth(day.lengthOfMonth()))
    } else {
        TaskyWidget().update(context, id)
    }
}

internal suspend fun saveOptions(context: Context, id: GlanceId, options: WidgetOptions) {
    updateAppWidgetState(context, id) { it[optionsKey] = Json.encodeToString(options) }
    TaskyWidget().update(context, id)
}
