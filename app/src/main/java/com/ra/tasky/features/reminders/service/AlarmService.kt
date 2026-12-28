package com.ra.tasky.features.reminders.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings.Global
import com.ra.tasky.common.utils.fireAt
import com.ra.tasky.common.utils.localized
import com.ra.tasky.core.di.graph
import com.ra.tasky.features.reminders.presentation.ReminderReceiver
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Reminder
import com.ra.tasky.features.tasks.model.Task

internal data class ScheduledReminder(val task: Task, val reminder: Reminder, val at: Long) {
    val key = "${task.id}.${reminder.id}.${reminder.revision}.$at"
}

private val Context.alarms get() = getSystemService(AlarmManager::class.java)!!

fun exactAlarmsAllowed(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    context.alarms.canScheduleExactAlarms()

// Only the next wake-up needs a system alarm, even for hundreds of future reminders.
private fun Context.scheduleNext(at: Long?) {
    val intent = Intent(this, ReminderReceiver::class.java)
    val request = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    if (at == null) {
        alarms.cancel(request)
        return
    }
    if (exactAlarmsAllowed(this)) {
        try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, request)
            return
        } catch (_: SecurityException) {
            // Access may have changed since the check.
        }
    }
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, request)
}

// The graph serializes refreshes. Never deliver from intent extras or replay old times after undo.
suspend fun reconcile(context: Context, tasks: List<Task>, settings: Settings) {
    val ui = localized(context, settings)
    val active = tasks.filter { it.active }.flatMap { task ->
        task.reminders.mapNotNull { reminder ->
            fireAt(task, reminder)?.let { ScheduledReminder(task, reminder, it) }
        }.distinctBy { it.at }
    }
    if (active.isNotEmpty()) ui.setupChannel(settings)
    val allowed = notificationsAllowed(context, settings)
    val valid = if (allowed) active.map { it.key }.toSet() else emptySet()
    val state = context.getSharedPreferences("tasky_alarms", Context.MODE_PRIVATE)
    val previous = state.getStringSet("scheduled", emptySet()).orEmpty()
    val summary = state.getStringSet("summary", emptySet()).orEmpty()
    context.notifications.activeNotifications.forEach { notification ->
        if (notification.id == REMINDER_ID && notification.tag !in valid) {
            context.notifications.cancel(notification.tag, REMINDER_ID)
        }
        if (notification.id == SUMMARY_ID && !valid.containsAll(summary)) {
            context.notifications.cancel(SUMMARY_ID)
        }
    }

    val boot = Global.getInt(context.contentResolver, Global.BOOT_COUNT, 0)
    val rebooted = state.getInt("boot", boot) != boot
    val now = System.currentTimeMillis()
    val pending = active.filter { allowed && it.reminder.deliveredFor == null }
    val (future, elapsed) = pending.partition { it.at > now }
    context.scheduleNext(future.minOfOrNull { it.at })

    val missed = mutableSetOf<String>()
    for (item in elapsed) {
        if (item.key !in previous) continue
        if (!context.graph.taskService.delivered(item.reminder.id, item.reminder.revision, item.at)) continue
        if (rebooted || now - item.at > 60 * 60_000L) {
            missed.add(item.key)
        } else {
            ui.notifyReminder(item, settings)
        }
    }
    if (missed.isNotEmpty()) ui.notifyMissed(missed.size, settings)
    state.edit()
        .putInt("boot", boot)
        .putStringSet("scheduled", future.map { it.key }.toSet())
        .putStringSet("summary", missed.ifEmpty { summary.intersect(valid) })
        .commit()
}
