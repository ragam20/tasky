package com.ra.tasky.features.tasks.presentation

import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Step
import com.ra.tasky.features.tasks.model.Task
import java.time.LocalDate

interface TaskActions {
    fun add(date: LocalDate?)
    fun detail(task: Task)
    fun edit(task: Task)
    fun complete(task: Task)
    fun step(task: Task, step: Step)
    fun save(task: Task, future: Boolean)
    fun trash(task: Task, future: Boolean)
    fun restore(task: Task)
    fun purge(task: Task)
    fun category(category: Category, onSaved: () -> Unit)
    fun settings(value: Settings)
    fun permissions()
    fun showMonth(lastDay: LocalDate)
}
