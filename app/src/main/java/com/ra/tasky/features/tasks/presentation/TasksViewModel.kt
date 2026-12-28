package com.ra.tasky.features.tasks.presentation

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ra.tasky.core.di.AppGraph
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.model.*
import com.ra.tasky.features.tasks.service.TRASH_TTL
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TaskState(
    val tasks: List<Task>,
    val categories: List<Category>,
    val settings: Settings,
    val now: LocalDateTime
)

sealed interface Notice {
    data class Message(val en: String, val id: String) : Notice
    data class Saved(val task: Task, val moved: Boolean, val checkPermission: Boolean) : Notice
    data class Deleted(val task: Task) : Notice
    data object Permissions : Notice
}

sealed interface Prompt {
    data class Checklist(val task: Task, val confirm: (Set<String>) -> Unit) : Prompt
    data class Successor(val count: Int, val confirm: () -> Unit) : Prompt
    data class Reload(val task: Task) : Prompt
}

class TasksViewModel(private val graph: AppGraph) : ViewModel(), TaskActions {
    private val service = graph.taskService
    private val events = Channel<Notice>(Channel.BUFFERED)
    val notices = events.receiveAsFlow()
    private val clock = graph.clock
    val state = combine(service.tasks, service.categoryList, graph.settings, clock) { tasks, categories, preferences, now ->
        val cutoff = System.currentTimeMillis() - TRASH_TTL
        TaskState(tasks.filter { it.deletedAt == null || it.deletedAt > cutoff }, categories, preferences, now)
    }.filter { it.categories.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var detailId by mutableStateOf<String?>(null)
    var editor by mutableStateOf<Task?>(null)
    var prompt by mutableStateOf<Prompt?>(null)
    private var saving = false

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Tasky", "Task operation failed", e)
                events.send(Notice.Message("Could not save changes. Try again.", "Gagal menyimpan. Coba lagi."))
            }
        }
    }

    fun resume() {
        graph.readClock()
        launch { graph.refresh() }
    }

    suspend fun tick() {
        while (true) {
            val previous = clock.value
            delay(60_050L - System.currentTimeMillis() % 60_000L)
            graph.readClock()
            if (previous.toLocalDate() != clock.value.toLocalDate()) resume()
        }
    }

    override fun showMonth(lastDay: LocalDate) {
        if (lastDay > LocalDate.now()) launch { graph.refresh(lastDay) }
    }

    override fun add(date: LocalDate?) {
        val prefs = state.value?.settings ?: return
        val category = prefs.categoryId.takeIf { id -> state.value?.categories?.any { it.id == id } == true }
        editor = Task(scheduled = date, priority = prefs.priority, categoryId = category ?: "personal")
    }

    override fun detail(task: Task) { detailId = task.id }
    override fun edit(task: Task) { editor = task }
    override fun complete(task: Task) = request(task, !task.completed)
    override fun step(task: Task, step: Step) = request(task, !step.done, stepId = step.id)

    fun request(
        task: Task, done: Boolean, revision: Long = task.revision, stepId: String? = null,
        confirmed: Boolean = false, reopen: Set<String> = emptySet(), consent: Map<String, Long>? = null
    ): Unit = launch {
        when (val result = service.setCompleted(task.id, done, revision, stepId, confirmed, reopen, consent)) {
            is Change.Confirm -> prompt = Prompt.Checklist(result.current) { ids ->
                request(result.current, done, confirmed = true, reopen = ids)
            }
            is Change.Successor -> prompt = Prompt.Successor(result.revisions.size) {
                request(task, done, revision, stepId, confirmed, reopen, result.revisions)
            }
            else -> handle(result)
        }
    }

    private fun handle(result: Change) {
        when (result) {
            is Change.Stale -> prompt = Prompt.Reload(result.current)
            Change.Missing -> {
                detailId = null
                events.trySend(Notice.Message("Task no longer available", "Tugas tidak tersedia lagi"))
            }
            Change.Invalid -> events.trySend(Notice.Message("Check the task details", "Periksa detail tugas"))
            else -> Unit
        }
    }

    override fun save(task: Task, future: Boolean) = persist(task, future, null)

    private fun persist(task: Task, future: Boolean, consent: Map<String, Long>?) {
        if (saving) return
        saving = true
        launch {
            try {
                val original = editor
                when (val result = service.save(task, future, consent)) {
                    Change.Saved -> {
                        editor = null
                        detailId = null
                        val moved = original?.revision != 0L && original?.scheduled != task.scheduled
                        val check = task.reminders.isNotEmpty() && original?.reminders != task.reminders
                        events.send(Notice.Saved(task, moved, check))
                    }
                    is Change.Successor -> prompt = Prompt.Successor(result.revisions.size) {
                        persist(task, future, result.revisions)
                    }
                    else -> handle(result)
                }
            } finally {
                saving = false
            }
        }
    }

    override fun trash(task: Task, future: Boolean) = launch {
        when (val result = service.trash(task, future)) {
            Change.Saved -> {
                detailId = null
                editor = null
                events.send(Notice.Deleted(task))
            }
            else -> handle(result)
        }
    }

    override fun restore(task: Task) = launch { handle(service.restore(task)) }
    override fun purge(task: Task) = launch { handle(service.purge(task)) }

    override fun category(category: Category, onSaved: () -> Unit) = launch {
        if (graph.categories.create(category)) onSaved()
        else events.send(Notice.Message("Category already exists", "Kategori sudah ada"))
    }

    override fun settings(value: Settings) = launch { graph.saveSettings(value) }
    override fun permissions() { events.trySend(Notice.Permissions) }
}
