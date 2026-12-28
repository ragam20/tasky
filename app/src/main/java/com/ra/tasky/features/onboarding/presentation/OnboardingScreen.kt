package com.ra.tasky.features.onboarding.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.appearance.presentation.BackgroundPicker
import com.ra.tasky.features.appearance.presentation.ThemePicker
import com.ra.tasky.features.profile.presentation.Avatar
import com.ra.tasky.features.profile.presentation.IdentityFields
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings

@Composable
fun OnboardingScreen(settings: Settings, onSave: (Settings) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(settings.name) }
    var avatar by rememberSaveable { mutableIntStateOf(settings.avatar) }
    var theme by rememberSaveable { mutableStateOf(settings.theme) }
    var backgrounds by rememberSaveable { mutableStateOf(settings.backgrounds) }
    val focus = LocalFocusManager.current
    BackHandler(enabled = step > 0) { step-- }
    Column(
        Modifier.fillMaxSize().imePadding().safeDrawingPadding().padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (step == 0) {
                Text("Tasky", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                IconButton(onClick = { focus.clearFocus(); step-- }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Kembali"))
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onSave(settings.copy(onboarded = true)) }) {
                Text(tr("Skip", "Lewati"))
            }
        }
        Crossfade(
            step, Modifier.weight(1f).widthIn(max = 480.dp).fillMaxWidth(),
            animationSpec = tween(if (settings.motion == Motion.MINIMAL) 0 else 210), label = "Welcome"
        ) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                when (page) {
                    0 -> Welcome()
                    1 -> {
                        Avatar(avatar, 80.dp)
                        StepTitle(tr("Your profile", "Profil saya"), tr(
                            "Your name and avatar stay on this device.",
                            "Nama dan avatar hanya disimpan di perangkat ini."
                        ))
                        IdentityFields(name, avatar, { name = it }, { avatar = it })
                    }
                    2 -> {
                        StepTitle(tr("Choose a theme", "Pilih tema"))
                        ThemePicker(theme, backgrounds) { theme = it }
                    }
                    3 -> {
                        StepTitle(tr("Choose a background", "Pilih latar"))
                        BackgroundPicker(theme, backgrounds[theme] ?: 0) { backgrounds = backgrounds + (theme to it) }
                    }
                }
            }
        }
        Row(
            Modifier.padding(vertical = 14.dp).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(step.toFloat() + 1, 1f..4f, 2)
            }, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(4) {
                val active = step == it
                val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                Spacer(Modifier.size(if (active) 24.dp else 7.dp, 7.dp).background(color, CircleShape))
            }
        }
        Button(
            onClick = {
                focus.clearFocus()
                if (step < 3) step++
                else onSave(settings.copy(
                    onboarded = true, name = name.trim(), avatar = avatar,
                    theme = theme, backgrounds = backgrounds
                ))
            },
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(bottom = 20.dp).heightIn(min = 54.dp)
        ) {
            Text(if (step == 3) tr("Get started", "Mulai") else tr("Continue", "Lanjut"),
                style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(10.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
        }
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String? = null) {
    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    if (subtitle != null) Text(subtitle, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Welcome() {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.size(246.dp)) {
        val r = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(colors.primary.copy(.26f), Color.Transparent), radius = r))
        drawCircle(colors.primary.copy(.32f), r * .79f, style = Stroke(1.dp.toPx()))
        drawCircle(colors.primary.copy(.30f), r * .60f, style = Stroke(1.dp.toPx()))
        rotate(-24f) {
            val orbit = Size(r * 1.98f, r * .64f)
            drawOval(colors.secondary.copy(.75f), center - Offset(orbit.width / 2, orbit.height / 2),
                orbit, style = Stroke(1.dp.toPx()))
            drawCircle(colors.secondary, r * .04f, center + Offset(.91f * r, -.12f * r))
            drawCircle(colors.primary, r * .06f, center + Offset(-.57f * r, -.55f * r))
        }
        drawCircle(Brush.linearGradient(listOf(colors.primary, colors.secondary)), r * .47f)
        val bend = center + Offset(-.06f * r, .16f * r)
        drawLine(colors.onPrimary, center - Offset(.20f * r, -.015f * r), bend, r * .076f, StrokeCap.Round)
        drawLine(colors.onPrimary, bend, center + Offset(.23f * r, -.15f * r), r * .076f, StrokeCap.Round)
    }
    Text(
        tr("Welcome to Tasky", "Selamat datang di Tasky"),
        fontSize = 32.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
    )
    Text(
        tr(
            "Plan today, set reminders and see your progress. Everything stays on your device.",
            "Atur tugas hari ini, pasang pengingat, dan pantau progres. Semua data tetap di perangkat ini."
        ),
        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp)
    )
}
