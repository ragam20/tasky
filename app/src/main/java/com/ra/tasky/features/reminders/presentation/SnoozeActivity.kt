package com.ra.tasky.features.reminders.presentation

import android.app.AlertDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.ra.tasky.common.utils.localized
import com.ra.tasky.common.utils.tr
import com.ra.tasky.core.di.graph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SnoozeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("reminderId") ?: return finish()
        val revision = intent.getLongExtra("reminderRevision", -1)
        lifecycleScope.launch {
            val ui = localized(this@SnoozeActivity, graph.settings.first())
            val minutes = listOf(5, 10, 15, 30, 60)
            val labels = minutes.map { ui.tr("$it minutes", "$it menit") }.toTypedArray()
            AlertDialog.Builder(this@SnoozeActivity)
                .setTitle(ui.tr("Snooze for", "Tunda selama"))
                .setItems(labels) { _, index ->
                    lifecycleScope.launch {
                        val until = System.currentTimeMillis() + minutes[index] * 60_000L
                        if (!graph.taskService.snooze(id, revision, until)) {
                            val message = ui.tr("This reminder has changed", "Pengingat ini sudah berubah")
                            Toast.makeText(ui, message, Toast.LENGTH_SHORT).show()
                        }
                        finish()
                    }
                }
                .setNegativeButton(ui.tr("Cancel", "Batal")) { _, _ -> finish() }
                .setOnCancelListener { finish() }
                .show()
        }
    }
}
