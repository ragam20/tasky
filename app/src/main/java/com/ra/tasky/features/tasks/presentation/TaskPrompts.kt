package com.ra.tasky.features.tasks.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr

@Composable
fun TaskPrompts(vm: TasksViewModel) {
    val prompt = vm.prompt ?: return
    val checklist = (prompt as? Prompt.Checklist)?.task
    val undo = checklist?.completed == true
    val steps = checklist?.steps.orEmpty()
    val remaining = steps.count { !it.done }
    var selected by rememberSaveable(checklist?.id, checklist?.revision) {
        mutableStateOf(emptyList<String>())
    }
    val label = when (prompt) {
        is Prompt.Reload -> tr("Review task", "Periksa tugas")
        is Prompt.Successor -> tr("Keep separately", "Simpan terpisah")
        is Prompt.Checklist -> if (undo) tr("Reopen", "Buka lagi") else tr("Complete all", "Selesaikan semua")
    }
    AlertDialog(
        onDismissRequest = { vm.prompt = null },
        title = { Text(when (prompt) {
            is Prompt.Reload -> tr("Task changed", "Tugas berubah")
            is Prompt.Successor -> tr("Keep later work?", "Simpan tugas berikutnya?")
            is Prompt.Checklist -> if (undo) tr("Reopen steps", "Buka kembali langkah")
                else tr("Finish remaining steps?", "Selesaikan langkah tersisa?")
        }) },
        text = {
            when (prompt) {
                is Prompt.Reload -> Text(tr("Review the latest version before making changes.",
                    "Periksa versi terbaru sebelum mengubah tugas."))
                is Prompt.Successor -> Text(tr(
                    "Reopening this occurrence will keep ${prompt.count} changed occurrences as separate tasks.",
                    "Membuka kembali kejadian ini akan menyimpan ${prompt.count} kejadian yang berubah sebagai tugas terpisah."
                ))
                is Prompt.Checklist -> if (!undo) {
                    val count = if (remaining == 1) "the remaining step" else "$remaining remaining steps"
                    Text(tr("Complete $count in “${prompt.task.title}”?",
                        "Selesaikan juga $remaining langkah tersisa di “${prompt.task.title}”?"))
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        CheckOption(tr("Select all", "Pilih semua"), selected.size == steps.size) {
                            selected = if (it) steps.map { step -> step.id } else emptyList()
                        }
                        steps.forEach { step ->
                            CheckOption(step.title, step.id in selected) {
                                selected = if (it) selected + step.id else selected - step.id
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !undo || selected.isNotEmpty(), onClick = {
                vm.prompt = null
                when (prompt) {
                    is Prompt.Reload -> {
                        vm.editor = null
                        vm.detail(prompt.task)
                    }
                    is Prompt.Successor -> prompt.confirm()
                    is Prompt.Checklist -> prompt.confirm(selected.toSet())
                }
            }) { Text(label) }
        },
        dismissButton = { TextButton(onClick = { vm.prompt = null }) { Text(tr("Cancel", "Batal")) } }
    )
}

@Composable
private fun CheckOption(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked, onCheckedChange = null)
        Text(label, Modifier.padding(start = 12.dp))
    }
}
