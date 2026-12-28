package com.ra.tasky.features.settings.presentation

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.appearance.presentation.*
import com.ra.tasky.features.reminders.service.channelId
import com.ra.tasky.features.reminders.service.exactAlarmsAllowed
import com.ra.tasky.features.reminders.service.notificationsAllowed
import com.ra.tasky.features.settings.model.*
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.model.Policy
import com.ra.tasky.features.tasks.model.Priority
import com.ra.tasky.features.tasks.presentation.TaskPanel
import com.ra.tasky.features.tasks.presentation.label
import com.ra.tasky.features.tasks.presentation.offsetLabel

@Composable
fun SettingsScreen(
    categories: List<Category>,
    settings: Settings,
    onSave: (Settings) -> Unit,
    onTrash: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"))
            }
            Text(tr("Settings", "Pengaturan"), style = MaterialTheme.typography.headlineMedium)
        }
        Section(tr("General", "Umum")) {
            Choice(Icons.Rounded.Language, tr("Language", "Bahasa"), settings.language, listOf("", "id", "en"), {
                when (it) {
                    "en" -> "English"
                    "id" -> "Bahasa Indonesia"
                    else -> tr("System language", "Bahasa sistem")
                }
            }) { onSave(settings.copy(language = it)) }
            Choice(Icons.Rounded.DateRange, tr("First day of the week", "Awal minggu"),
                settings.mondayFirst, listOf(true, false), {
                    if (it) tr("Monday", "Senin") else tr("Sunday", "Minggu")
                }) { onSave(settings.copy(mondayFirst = it)) }
            Choice(Icons.Rounded.Schedule, tr("Time format", "Format waktu"),
                settings.use24h, listOf(true, false), {
                    if (it) tr("24-hour", "24 jam") else tr("12-hour", "12 jam")
                }) { onSave(settings.copy(use24h = it)) }
        }
        Section(tr("Appearance", "Tampilan")) {
            ArtworkOption(settings, true, onSave)
            ArtworkOption(settings, false, onSave)
            Choice(Icons.Rounded.Animation, tr("Animation", "Animasi"), settings.motion, Motion.entries, {
                when (it) {
                    Motion.MINIMAL -> tr("Minimal", "Minimal")
                    Motion.MODERATE -> tr("Moderate", "Sedang")
                    Motion.IMMERSIVE -> tr("Immersive", "Imersif")
                }
            }) { onSave(settings.copy(motion = it)) }
            Choice(Icons.Rounded.ViewAgenda, tr("Task display", "Tampilan tugas"), settings.density,
                Density.entries, { it.label() }) { onSave(settings.copy(density = it)) }
        }
        Section(tr("Task preferences", "Preferensi tugas")) {
            Choice(Icons.Rounded.Flag, tr("Default priority", "Prioritas awal"), settings.priority,
                Priority.entries, { it.label() }) { onSave(settings.copy(priority = it)) }
            Choice(Icons.Rounded.Category, tr("Default category", "Kategori awal"), settings.categoryId,
                categories.map { it.id }, { id -> categories.find { it.id == id }?.label() ?: "—" }
            ) { onSave(settings.copy(categoryId = it)) }
            Choice(Icons.Rounded.Layers, tr("Group by", "Kelompokkan menurut"), settings.grouping,
                Grouping.entries, { it.label() }) { onSave(settings.copy(grouping = it)) }
            Choice(Icons.Rounded.Repeat, tr("Unfinished recurring tasks", "Tugas berulang yang belum selesai"),
                settings.policy, Policy.entries, { it.label() }) { onSave(settings.copy(policy = it)) }
        }
        Section(tr("Notifications", "Notifikasi")) {
            Toggle(Icons.AutoMirrored.Rounded.VolumeUp, tr("Sound", "Suara"), settings.sound) { onSave(settings.copy(sound = it)) }
            Toggle(Icons.Rounded.Vibration, tr("Vibration", "Getaran"), settings.vibrate) { onSave(settings.copy(vibrate = it)) }
            Choice(Icons.Rounded.Notifications, tr("Default reminder", "Pengingat awal"),
                settings.reminderOffset, listOf(null, 0, 15, 60, 1440), {
                    if (it == null) tr("Off", "Nonaktif") else offsetLabel(it)
                }) { onSave(settings.copy(reminderOffset = it)) }
            PermissionRows(settings)
        }
        Section(tr("Widget defaults", "Preferensi awal widget")) {
            Choice(Icons.Rounded.Widgets, tr("Theme", "Tema"), settings.widgetTheme, listOf(null) + Theme.entries, {
                if (it == null) tr("Follow app", "Ikuti aplikasi") else themeName(it)
            }) { onSave(settings.copy(widgetTheme = it)) }
            Choice(Icons.Rounded.CalendarMonth, tr("Calendar indicator", "Penanda kalender"),
                settings.indicator, Indicator.entries, {
                    when (it) {
                        Indicator.DOTS -> tr("Category dots", "Titik kategori")
                        Indicator.COUNT -> tr("Task count", "Jumlah tugas")
                        Indicator.PROGRESS -> tr("Progress ring", "Lingkar progres")
                    }
                }) { onSave(settings.copy(indicator = it)) }
            Text(
                tr("Widgets with custom settings keep their own appearance.",
                    "Widget dengan pengaturan khusus tetap memakai tampilannya sendiri."),
                modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Section(tr("Data", "Data")) {
            Option(
                Icons.Rounded.DeleteOutline, tr("Trash", "Sampah"),
                tr("Restore or permanently delete tasks within 30 days.", "Pulihkan atau hapus permanen tugas dalam 30 hari."),
                onClick = onTrash
            )
        }
        Section(tr("About", "Tentang")) {
            val version = remember(context) {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            }
            Option(Icons.Rounded.Info, "Tasky", tr("Version $version", "Versi $version"))
            Licenses()
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun Option(
    icon: ImageVector,
    title: String,
    detail: String? = null,
    enabled: Boolean? = null,
    external: Boolean = false,
    warning: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val action = when {
        onClick == null -> Modifier
        enabled != null -> Modifier.toggleable(enabled, role = Role.Switch) { onClick() }
        else -> Modifier.clickable(role = Role.Button, onClick = onClick)
    }
    Row(
        Modifier.fillMaxWidth().then(action).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, null, tint = if (warning) colors.error else colors.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall,
                    color = if (warning) colors.error else colors.onSurfaceVariant)
            }
        }
        if (enabled != null) Switch(checked = enabled, onCheckedChange = null)
        else if (onClick != null) {
            Icon(
                if (external) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.ChevronRight,
                if (external) tr("Open Android settings", "Buka pengaturan Android") else null,
                tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun Toggle(icon: ImageVector, title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Option(icon, title, enabled = value, onClick = { onChange(!value) })
}

@Composable
private fun <T> Choice(
    icon: ImageVector,
    title: String,
    selected: T,
    values: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Option(icon, title, label(selected)) { open = true }
    if (open) {
        TaskPanel(title, { open = false }) {
            Column(Modifier.selectableGroup()) {
                values.forEach { value ->
                    val checked = selected == value
                    Row(
                        Modifier.fillMaxWidth().selectable(checked, role = Role.RadioButton) {
                            open = false
                            if (!checked) onSelect(value)
                        }.heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RadioButton(checked, onClick = null)
                        Text(label(value))
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkOption(settings: Settings, chooseTheme: Boolean, onSave: (Settings) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val title = if (chooseTheme) tr("Theme", "Tema") else tr("Background", "Latar")
    val value = if (chooseTheme) themeName(settings.theme) else backgroundName(settings.theme, settings.background)
    Option(if (chooseTheme) Icons.Rounded.Palette else Icons.Rounded.Wallpaper, title, value) { open = true }
    if (open) {
        var theme by rememberSaveable { mutableStateOf(settings.theme) }
        var index by rememberSaveable { mutableIntStateOf(settings.background) }
        TaskPanel(title, { open = false }, footer = {
            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                onClick = {
                    if (chooseTheme) onSave(settings.copy(theme = theme))
                    else onSave(settings.copy(backgrounds = settings.backgrounds + (theme to index)))
                    open = false
                }
            ) { Text(tr("Save", "Simpan")) }
        }) {
            if (chooseTheme) ThemePicker(theme, settings.backgrounds) { theme = it }
            else BackgroundPicker(theme, index) { index = it }
        }
    }
}

@Composable
private fun PermissionRows(settings: Settings) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(notificationsAllowed(context, settings)) }
    var exact by remember { mutableStateOf(exactAlarmsAllowed(context)) }
    LifecycleResumeEffect(settings.sound, settings.vibrate) {
        notifications = notificationsAllowed(context, settings)
        exact = exactAlarmsAllowed(context)
        onPauseOrDispose {}
    }
    Option(
        Icons.Rounded.NotificationsActive, tr("Notification access", "Izin notifikasi"),
        if (notifications) tr("Allowed", "Diizinkan")
        else tr("Blocked. Tasky cannot show reminders.", "Diblokir. Tasky tidak dapat menampilkan pengingat."),
        external = true, warning = !notifications
    ) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val id = channelId(settings)
        val intent = if (manager?.areNotificationsEnabled() == true && manager.getNotificationChannel(id) != null) {
            Intent(AndroidSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_CHANNEL_ID, id)
        } else Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
        context.openSettings(intent.putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName))
    }
    val blocked = tr("Flexible alarms only. Reminders may be late.", "Alarm fleksibel saja. Pengingat dapat terlambat.")
    val state = if (exact) tr("Allowed", "Diizinkan") else blocked
    val title = tr("Exact alarms", "Alarm presisi")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Option(Icons.Rounded.Alarm, title, state, external = true, warning = !exact) {
            context.openSettings(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
        }
    } else Option(Icons.Rounded.Alarm, title, state)
}

private fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }
}

@Composable
private fun Licenses() {
    val title = tr("Open source licenses", "Lisensi sumber terbuka")
    var open by rememberSaveable { mutableStateOf(false) }
    Option(Icons.Rounded.Description, title) { open = true }
    if (open) {
        TaskPanel(title, { open = false }) {
            Text("AndroidX · Jetpack Compose · Material Icons · Glance · Room · DataStore · Navigation · WorkManager · AppCompat")
            Text("Kotlin · kotlinx.coroutines · kotlinx.serialization · Okio")
            LicenseLink("Apache License 2.0", "https://www.apache.org/licenses/LICENSE-2.0")
            HorizontalDivider()
            Text("SQLite")
            LicenseLink(tr("Public domain", "Domain publik"), "https://www.sqlite.org/copyright.html")
            val context = LocalContext.current
            val apache = remember(context) {
                context.classLoader.getResourceAsStream("META-INF/androidx/annotation/annotation/LICENSE.txt")
                    ?.bufferedReader()?.use { it.readText().trim() }
            }
            if (apache != null) {
                HorizontalDivider()
                Text(apache, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LicenseLink(title: String, url: String) {
    val link = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    Text(buildAnnotatedString { withLink(LinkAnnotation.Url(url, link)) { append(title) } },
        modifier = Modifier.padding(vertical = 10.dp))
}
