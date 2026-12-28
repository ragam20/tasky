package com.ra.tasky.features.tasks.model

sealed interface Change {
    data object Saved : Change
    data object NoChange : Change
    data object Invalid : Change
    data object Missing : Change
    data class Stale(val current: Task) : Change
    data class Confirm(val current: Task) : Change
    data class Successor(val current: Task, val revisions: Map<String, Long>) : Change
}
