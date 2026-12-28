package com.ra.tasky.common.utils

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.ra.tasky.features.tasks.model.Category
import java.time.LocalTime
import java.time.format.DateTimeFormatter

fun Context.tr(en: String, id: String): String =
    if (resources.configuration.locales[0].language in setOf("id", "in")) id else en

@Composable
fun tr(en: String, id: String): String =
    if (LocalConfiguration.current.locales[0].language in setOf("id", "in")) id else en

@Composable
fun Category.label(): String = when (id) {
    "personal" -> tr("Personal", "Pribadi")
    "work" -> tr("Work", "Kerja")
    else -> name
}

fun clockText(minute: Int, use24h: Boolean): String = LocalTime.of(minute / 60, minute % 60)
    .format(DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a"))
