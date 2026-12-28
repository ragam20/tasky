package com.ra.tasky.common.utils

import android.content.Context
import android.content.res.Configuration
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Reminder
import com.ra.tasky.features.tasks.model.Task
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

fun localized(context: Context, settings: Settings): Context {
    if (settings.language.isEmpty()) return context
    val config = Configuration(context.resources.configuration)
    config.setLocale(Locale.forLanguageTag(settings.language))
    return context.createConfigurationContext(config)
}

fun fireAt(task: Task, reminder: Reminder): Long? {
    reminder.snoozedUntil?.let { return it }
    val local = reminder.custom ?: run {
        val due = task.due ?: return null
        val time = task.dueMinute ?: return null
        val offset = reminder.offset ?: return null
        due.atStartOfDay().plusMinutes(time.toLong() - offset)
    }
    return local.localInstant()
}

// A wall-clock time in a DST gap fires at the first valid time after the gap.
// In a repeated hour atZone chooses the first offset, giving one delivery.
fun LocalDateTime.localInstant(): Long {
    val zone = ZoneId.systemDefault()
    val change = zone.rules.getTransition(this)
    val valid = if (change?.isGap == true) change.dateTimeAfter else this
    return valid.atZone(zone).toInstant().toEpochMilli()
}
