package com.ra.tasky.core.di

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ra.tasky.core.database.TaskyDatabase
import com.ra.tasky.core.database.repository.TaskRepository
import com.ra.tasky.features.categories.service.CategoryService
import com.ra.tasky.features.reminders.service.reconcile
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.settings.service.SettingsService
import com.ra.tasky.features.tasks.di.provideTaskService
import com.ra.tasky.features.widget.service.updateWidgets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class TaskyApp : Application() {
    val graph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        DailyMaintenance.schedule(this)
    }
}

val Context.graph: AppGraph get() = (applicationContext as TaskyApp).graph

class AppGraph(private val context: Context) {
    private val db = Room.databaseBuilder<TaskyDatabase>(context, "tasky.db")
        .setDriver(AndroidSQLiteDriver())
        .build()
    private val repository = TaskRepository(db)
    private val preferences = SettingsService(context)
    val settings = preferences.settings
    val categories = CategoryService(repository)
    val taskService = provideTaskService(repository) { refresh() }
    private val lock = Mutex()
    private var lastZone: ZoneId? = null
    private val deviceTime = MutableStateFlow(LocalDateTime.now())
    val clock = deviceTime.asStateFlow()

    fun readClock() {
        deviceTime.value = LocalDateTime.now()
    }

    suspend fun saveSettings(value: Settings) {
        preferences.save(value)
        refresh()
    }

    suspend fun refresh(through: LocalDate? = null): Unit = withContext(Dispatchers.IO) {
        lock.withLock {
            readClock()
            val zone = ZoneId.systemDefault()
            if (lastZone == null) categories.seed()
            taskService.maintain(through, updateTimes = lastZone != zone)
            lastZone = zone
            val current = settings.first()
            // A system failure can be retried from Room without replaying a user mutation.
            effect("reminders") { reconcile(context, taskService.snapshot(), current) }
            effect("widgets") { updateWidgets(context) }
        }
    }

    private suspend fun effect(name: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Tasky", "Could not refresh $name", e)
        }
    }
}
