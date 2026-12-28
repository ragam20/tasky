package com.ra.tasky.features.reminders.presentation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ra.tasky.core.di.graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private fun BroadcastReceiver.receive(block: suspend () -> Unit) {
    val result = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            result.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = receive {
        if (intent.getStringExtra("action") == "complete") {
            val id = intent.getStringExtra("taskId") ?: return@receive
            val reminder = intent.getStringExtra("reminderId")
            val revision = intent.getLongExtra("reminderRevision", -1)
            val service = context.graph.taskService
            val task = service.snapshot().find { it.id == id }
            if (task != null && task.active && task.reminders.any {
                    it.id == reminder && it.revision == revision && it.deliveredFor != null
                } && service.complete(id, true, task.revision)) return@receive
        }
        context.graph.refresh()
    }
}

class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = receive {
        context.graph.refresh()
    }
}
