package com.ra.tasky.features.widget.model

import android.content.Context
import com.ra.tasky.features.settings.model.Indicator
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.settings.model.Theme
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Status
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.ui.theme.themeColors
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime

@Serializable
internal data class WidgetOptions(
    val theme: Theme?,
    val backgrounds: Map<Theme, Int>,
    val indicator: Indicator,
    val opacity: Int = 95,
    val textSize: Int = 14,
    val categoryId: String? = null,
    val showCompleted: Boolean = true
) : java.io.Serializable

internal data class WidgetData(
    val ui: Context,
    val today: LocalDate,
    val settings: Settings,
    val categories: List<Category>,
    val tasks: List<Task>
)

internal class WidgetView(
    val data: WidgetData,
    val options: WidgetOptions,
    val selected: LocalDate
) {
    val theme = options.theme ?: data.settings.theme
    val background = if (options.theme == null) data.settings.background else options.backgrounds[theme] ?: 0
    val colors = themeColors(theme, background)
    val locale = data.ui.resources.configuration.locales[0]
    private val tasks = data.tasks.filter { options.categoryId == null || it.categoryId == options.categoryId }

    fun onDay(day: LocalDate) = tasks.filter { it.on(day) }

    fun rows(small: Boolean): List<Task> {
        val now = LocalDateTime.now()
        val visible = if (small) tasks.filter { it.today(data.today) } else onDay(selected)
        return visible.filter { options.showCompleted || !it.completed }
            .sortedWith(compareBy<Task> { !it.active }.thenBy { it.status(now) != Status.OVERDUE }
                .thenByDescending { it.priority }.thenBy { it.scheduledMinute ?: it.dueMinute ?: 1440 })
    }
}
