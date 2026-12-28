package com.ra.tasky.features.settings.model

import com.ra.tasky.features.tasks.model.Policy
import com.ra.tasky.features.tasks.model.Priority
import kotlinx.serialization.Serializable

enum class Theme { SCI_FI, PAPER, NATURE, MINIMAL, JAPANESE }
enum class Motion { MINIMAL, MODERATE, IMMERSIVE }
enum class Density { COMPACT, STANDARD, DETAILED }
enum class Grouping { STATUS, TIME, PRIORITY, CATEGORY }
enum class Indicator { DOTS, COUNT, PROGRESS }

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    val name: String = "",
    val avatar: Int = 0,
    val theme: Theme = Theme.SCI_FI,
    val backgrounds: Map<Theme, Int> = emptyMap(),
    val motion: Motion = Motion.MODERATE,
    val language: String = "", // system, en or id
    val mondayFirst: Boolean = true,
    val use24h: Boolean = true,
    val density: Density = Density.STANDARD,
    val grouping: Grouping = Grouping.STATUS,
    val categoryId: String = "personal",
    val priority: Priority = Priority.NONE,
    val policy: Policy = Policy.MISS,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val reminderOffset: Int? = null,
    val widgetTheme: Theme? = null,
    val indicator: Indicator = Indicator.PROGRESS
) {
    val background get() = backgrounds[theme] ?: 0
}
