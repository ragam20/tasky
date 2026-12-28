package com.ra.tasky.features.reminders.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.ra.tasky.ActionActivity
import com.ra.tasky.R
import com.ra.tasky.common.utils.clockText
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.reminders.presentation.ReminderReceiver
import com.ra.tasky.features.reminders.presentation.SnoozeActivity
import com.ra.tasky.features.settings.model.Settings
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal const val REMINDER_ID = 1
internal const val SUMMARY_ID = 2

internal val Context.notifications get() = getSystemService(NotificationManager::class.java)!!

// Android owns channel behavior once created. Preserve the user's system overrides per combination.
fun channelId(settings: Settings) = "reminders.${settings.sound}.${settings.vibrate}"

fun notificationsAllowed(context: Context, settings: Settings): Boolean =
    context.notifications.areNotificationsEnabled() &&
        context.notifications.getNotificationChannel(channelId(settings))?.importance != NotificationManager.IMPORTANCE_NONE

internal fun Context.setupChannel(settings: Settings) {
    val label = when {
        settings.sound && settings.vibrate -> tr("Sound and vibration", "Suara dan getaran")
        settings.sound -> tr("Sound", "Suara")
        settings.vibrate -> tr("Vibration", "Getaran")
        else -> tr("Silent", "Senyap")
    }
    val name = tr("Reminders · $label", "Pengingat · $label")
    val channel = NotificationChannel(channelId(settings), name, NotificationManager.IMPORTANCE_HIGH)
    channel.enableVibration(settings.vibrate)
    val sound = if (settings.sound) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) else null
    channel.setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
    notifications.createNotificationChannel(channel)
}

private fun Context.notification(settings: Settings) = NotificationCompat.Builder(this, channelId(settings))
    .setSmallIcon(R.drawable.tasky_notification_icon)
    .setCategory(NotificationCompat.CATEGORY_REMINDER)
    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
    .setAutoCancel(true)

private const val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

private fun Context.post(tag: String?, id: Int, message: Notification) {
    // Access can change while the reminder is being checked against the database.
    if (Build.VERSION.SDK_INT >= 33 &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    notifications.notify(tag, id, message)
}

internal fun Context.notifyReminder(item: ScheduledReminder, settings: Settings) {
    val (task, reminder) = item
    fun action(name: String, target: Class<*> = ActionActivity::class.java): PendingIntent {
        val intent = Intent(this, target)
            .setData(Uri.parse("tasky://notification/$name/${item.key}"))
            .putExtra("action", name)
            .putExtra("taskId", task.id)
            .putExtra("revision", task.revision)
            .putExtra("reminderId", reminder.id)
            .putExtra("reminderRevision", reminder.revision)
        return if (target == ReminderReceiver::class.java) {
            PendingIntent.getBroadcast(this, 0, intent, flags)
        } else {
            PendingIntent.getActivity(this, 0, intent, flags)
        }
    }

    val due = task.due?.let {
        val date = it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(resources.configuration.locales[0]))
        val time = task.dueMinute?.let { minute -> " · " + clockText(minute, settings.use24h) }.orEmpty()
        tr("Due $date$time", "Tenggat $date$time")
    }
    val done = if (task.steps.any { !it.done }) action("complete")
        else action("complete", ReminderReceiver::class.java)
    val message = notification(settings)
        .setContentTitle(task.title)
        .setContentText(due ?: tr("Task reminder", "Pengingat tugas"))
        .setContentIntent(action("detail"))
        .addAction(0, tr("Done", "Selesai"), done)
        .addAction(0, tr("Snooze", "Tunda"), action("snooze", SnoozeActivity::class.java))
        .addAction(0, tr("Reschedule", "Jadwal ulang"), action("edit"))
        .build()
    post(item.key, REMINDER_ID, message)
}

internal fun Context.notifyMissed(count: Int, settings: Settings) {
    val intent = Intent(this, ActionActivity::class.java).putExtra("action", "calendar")
    val message = notification(settings)
        .setContentTitle(tr("Missed reminders ($count)", "Pengingat terlewat ($count)"))
        .setContentText(tr("Open Tasky to review your tasks", "Buka Tasky untuk melihat tugas"))
        .setContentIntent(PendingIntent.getActivity(this, 0, intent, flags))
        .build()
    post(null, SUMMARY_ID, message)
}
