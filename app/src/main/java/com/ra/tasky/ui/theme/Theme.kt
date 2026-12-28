package com.ra.tasky.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ra.tasky.features.settings.model.Motion
import com.ra.tasky.features.settings.model.Settings

@Composable
fun TaskyTheme(settings: Settings, content: @Composable () -> Unit) {
    val colors = themeColors(settings.theme, settings.background)
    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = remember(view) {
            generateSequence<Context>(view.context) { (it as? ContextWrapper)?.baseContext }
                .filterIsInstance<Activity>().firstOrNull()
        }
        SideEffect {
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = colors.background.luminance() > .5f
                controller.isAppearanceLightNavigationBars = colors.surface.luminance() > .5f
            }
        }
    }
    MaterialTheme(colorScheme = colors, typography = Typography) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val width = constraints.maxWidth.coerceIn(1, 960)
                val height = (constraints.maxHeight * width / constraints.maxWidth.coerceAtLeast(1)).coerceIn(1, 2160)
                val bitmap = remember(settings.theme, settings.background, width, height) {
                    backgroundBitmap(settings.theme, settings.background, width, height).asImageBitmap()
                }
                val drift = if (settings.motion == Motion.IMMERSIVE) {
                    rememberInfiniteTransition(label = "Sky").animateFloat(
                        1f, 1.05f, infiniteRepeatable(tween(18000), RepeatMode.Reverse), label = "Drift"
                    )
                } else null
                Image(
                    bitmap, contentDescription = null,
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = drift?.value ?: 1f
                        scaleY = scaleX
                    },
                    contentScale = ContentScale.FillBounds
                )
                content()
            }
        }
    }
}
