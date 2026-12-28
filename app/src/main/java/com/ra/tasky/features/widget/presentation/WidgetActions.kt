package com.ra.tasky.features.widget.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.ra.tasky.ActionActivity
import com.ra.tasky.common.utils.localized
import com.ra.tasky.common.utils.tr
import com.ra.tasky.core.di.graph
import com.ra.tasky.features.tasks.model.Policy
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.widget.service.selectDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal fun Context.open(
    action: String, widgetId: Int, date: LocalDate? = null, task: Task? = null
): Action = actionStartActivity(
    Intent(this, ActionActivity::class.java)
        .setData(Uri.parse("tasky://widget/$widgetId/$action/$date/${task?.id}/${task?.revision}"))
        .putExtra("action", action)
        .putExtra("widgetId", widgetId)
        .putExtra("date", date?.toString())
        .putExtra("taskId", task?.id)
        .putExtra("revision", task?.revision ?: -1L)
)

private val dayKey = ActionParameters.Key<Long>("day")
private val taskKey = ActionParameters.Key<String>("taskId")
private val revisionKey = ActionParameters.Key<Long>("revision")
private val completedKey = ActionParameters.Key<Boolean>("completed")

internal fun select(day: LocalDate) =
    actionRunCallback<SelectDay>(actionParametersOf(dayKey to day.toEpochDay()))

class SelectDay : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val day = parameters[dayKey] ?: return
        selectDate(context, glanceId, LocalDate.ofEpochDay(day))
    }
}

internal fun Context.check(task: Task, widgetId: Int): Action {
    val confirm = if (task.completed) task.steps.isNotEmpty() || task.rule?.policy == Policy.WAIT
        else task.steps.any { !it.done }
    if (confirm) return open(if (task.completed) "undo" else "complete", widgetId, task = task)
    return actionRunCallback<SetCompletion>(
        actionParametersOf(taskKey to task.id, revisionKey to task.revision, completedKey to !task.completed)
    )
}

class SetCompletion : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[taskKey] ?: return
        val revision = parameters[revisionKey] ?: return
        val completed = parameters[completedKey] ?: return
        val service = context.graph.taskService
        if (!service.complete(id, completed, revision)) {
            val ui = localized(context, context.graph.settings.first())
            val unavailable = service.snapshot().none { it.id == id && it.deletedAt == null }
            val message = if (unavailable) ui.tr("Task no longer available", "Tugas tidak tersedia lagi")
                else ui.tr("Task changed. Review it in Tasky.", "Tugas berubah. Periksa di Tasky.")
            withContext(Dispatchers.Main) { Toast.makeText(ui, message, Toast.LENGTH_SHORT).show() }
            context.graph.refresh()
        }
    }
}
