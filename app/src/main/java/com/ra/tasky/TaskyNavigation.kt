package com.ra.tasky

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.calendar.presentation.CalendarScreen
import com.ra.tasky.features.profile.presentation.ProfileScreen
import com.ra.tasky.features.reminders.service.exactAlarmsAllowed
import com.ra.tasky.features.reminders.service.notificationsAllowed
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.settings.presentation.SettingsScreen
import com.ra.tasky.features.tasks.presentation.*
import com.ra.tasky.features.trash.presentation.TrashSheet
import com.ra.tasky.features.widget.presentation.WidgetSettingsScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable private data object Home : NavKey
@Serializable private data object Preferences : NavKey
@Serializable private data class WidgetSettings(val id: Int) : NavKey
private enum class Tab { TASKS, CALENDAR, PROFILE }

@Composable
fun TaskyNavigation(vm: TasksViewModel, state: TaskState, action: Intent?) {
    val (tasks, categories, prefs, now) = state
    val context = LocalContext.current
    val tabs = rememberSaveableStateHolder()
    val stack = rememberNavBackStack(Home)
    var tab by rememberSaveable { mutableStateOf(Tab.TASKS) }
    var date by rememberSaveable { mutableStateOf(now.toLocalDate()) }
    var dateRequest by rememberSaveable { mutableIntStateOf(0) }
    var trash by rememberSaveable { mutableStateOf(false) }
    var consumed by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    fun showDate(day: LocalDate) {
        date = day
        dateRequest++
        tab = Tab.CALENDAR
    }

    LaunchedEffect(action) {
        if (action == null || consumed) return@LaunchedEffect
        consumed = true
        val day = action.getStringExtra("date")?.let(LocalDate::parse) ?: LocalDate.now()
        val id = action.getStringExtra("taskId")
        val task = tasks.find { it.id == id && it.deletedAt == null }
        when (val type = action.getStringExtra("action")) {
            "widget" -> stack.add(WidgetSettings(action.getIntExtra("widgetId", -1)))
            "add" -> vm.add(day)
            "calendar" -> showDate(day)
            else -> if (task == null) {
                snackbar.showSnackbar(context.tr("Task no longer available", "Tugas tidak tersedia lagi"))
            } else when (type) {
                "edit" -> vm.edit(task)
                "detail" -> vm.detail(task)
                "complete", "undo" -> {
                    vm.detail(task)
                    vm.request(task, type == "complete", action.getLongExtra("revision", -1L))
                }
            }
        }
    }

    fun back() {
        if (stack.last() is WidgetSettings) (context as Activity).finish()
        else if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 80.dp)) },
        bottomBar = {
            if (stack.last() == Home) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { item ->
                    val label = when (item) {
                        Tab.TASKS -> tr("Tasks", "Tugas")
                        Tab.CALENDAR -> tr("Calendar", "Kalender")
                        Tab.PROFILE -> tr("Profile", "Profil")
                    }
                    val icon = when (item) {
                        Tab.TASKS -> Icons.Rounded.CheckCircle
                        Tab.CALENDAR -> Icons.Rounded.CalendarMonth
                        Tab.PROFILE -> Icons.Rounded.Person
                    }
                    NavigationBarItem(selected = item == tab, onClick = { tab = item },
                        icon = { Icon(icon, null) }, label = { Text(label) })
                }
            }
        }
    ) { padding ->
        NavDisplay(
            backStack = stack, onBack = { back() },
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            entryProvider = entryProvider {
                entry<Home> {
                    BackHandler(tab != Tab.TASKS) { tab = Tab.TASKS }
                    tabs.SaveableStateProvider(tab) {
                        when (tab) {
                            Tab.TASKS -> TasksScreen(tasks, categories, prefs, now, vm)
                            Tab.CALENDAR -> key(dateRequest) {
                                CalendarScreen(tasks, categories, prefs, now, vm, date)
                            }
                            Tab.PROFILE -> {
                                val history = remember(tasks, now.toLocalDate()) {
                                    tasks.filterNot {
                                        it.active && it.origin != null && it.origin > now.toLocalDate() && it.revision == 1L
                                    }
                                }
                                ProfileScreen(history, categories, prefs, now, vm::settings,
                                    { stack.add(Preferences) }, vm::detail)
                            }
                        }
                    }
                }
                entry<Preferences> {
                    SettingsScreen(categories, prefs, vm::settings, { trash = true }, ::back)
                }
                entry<WidgetSettings> { WidgetSettingsScreen(it.id, ::back) }
            }
        )
    }
    if (trash) TrashSheet(tasks, now, vm) { trash = false }
    val editor = vm.editor
    if (editor != null) {
        TaskSheet(editor, editor.revision == 0L, categories, prefs, vm) { vm.editor = null }
    } else {
        tasks.firstOrNull { it.id == vm.detailId && it.deletedAt == null }?.let { task ->
            TaskDetail(task, categories, prefs, vm) { vm.detailId = null }
        }
    }
    TaskPrompts(vm)
    Notices(vm, prefs, snackbar, ::showDate)
}

@Composable
private fun Notices(vm: TasksViewModel, settings: Settings, host: SnackbarHostState, showDate: (LocalDate) -> Unit) {
    val context = LocalContext.current
    val prefs by rememberUpdatedState(settings)
    var explain by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.resume()
        explain = !granted || !exactAlarmsAllowed(context)
    }
    LaunchedEffect(vm, context) {
        vm.notices.collect { notice ->
            host.currentSnackbarData?.dismiss()
            when (notice) {
                is Notice.Message -> Toast.makeText(context, context.tr(notice.en, notice.id), Toast.LENGTH_SHORT).show()
                is Notice.Deleted -> launch {
                    val result = host.showSnackbar(
                        context.tr("Moved to Trash for 30 days", "Dipindahkan ke Sampah selama 30 hari"),
                        context.tr("Undo", "Urungkan"), duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.restore(notice.task)
                }
                is Notice.Saved -> {
                    if (notice.checkPermission) {
                        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else explain = !notificationsAllowed(context, prefs) || !exactAlarmsAllowed(context)
                    }
                    launch {
                        val day = notice.task.scheduled?.takeIf { notice.moved }
                        val result = host.showSnackbar(
                            if (day == null) context.tr("Task saved", "Tugas disimpan")
                            else {
                                val date = day.format(java.time.format.DateTimeFormatter
                                    .ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
                                    .withLocale(context.resources.configuration.locales[0]))
                                context.tr("Scheduled for $date", "Dijadwalkan $date")
                            },
                            if (day == null) context.tr("View task", "Lihat tugas") else context.tr("View date", "Lihat tanggal"),
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            if (day != null) showDate(day) else vm.detail(notice.task)
                        }
                    }
                }
                Notice.Permissions -> context.openPermissions(prefs)
            }
        }
    }
    if (explain) {
        val blocked = !notificationsAllowed(context, prefs)
        AlertDialog(
            onDismissRequest = { explain = false },
            title = { Text(if (blocked) tr("Notifications blocked", "Notifikasi diblokir")
                else tr("Reminders may be delayed", "Pengingat mungkin terlambat")) },
            text = { Text(if (blocked) tr("The task was saved. Allow notifications to see reminders.",
                "Tugas disimpan. Izinkan notifikasi agar pengingat terlihat.")
                else tr("Allow exact alarms for on-time reminders, or keep flexible reminders.",
                    "Izinkan alarm presisi agar tepat waktu, atau tetap gunakan alarm fleksibel.")) },
            confirmButton = {
                TextButton(onClick = { explain = false; context.openPermissions(prefs) }) {
                    Text(tr("Settings", "Pengaturan"))
                }
            },
            dismissButton = { TextButton(onClick = { explain = false }) { Text(tr("Close", "Tutup")) } }
        )
    }
}

private fun Context.openPermissions(settings: Settings) {
    val uri = Uri.fromParts("package", packageName, null)
    val intent = if (Build.VERSION.SDK_INT >= 31 && notificationsAllowed(this, settings) && !exactAlarmsAllowed(this))
        Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, uri)
    else Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, packageName)
    startActivity(if (intent.resolveActivity(packageManager) != null) intent
        else Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
}
