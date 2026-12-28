package com.ra.tasky.features.widget.presentation

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.ra.tasky.features.settings.model.Indicator
import com.ra.tasky.features.tasks.model.Task
import com.ra.tasky.features.widget.model.WidgetView
import com.ra.tasky.ui.theme.backgroundBitmap
import java.time.LocalDate

// Small bitmaps keep the combined responsive RemoteViews within the launcher's memory budget.
internal fun WidgetView.panel(height: Int): Bitmap {
    val image = backgroundBitmap(theme, background, 240, height)
    Canvas(image).drawColor(colors.background.copy(alpha = .38f).toArgb())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        alpha = options.opacity * 255 / 100
    }
    return Bitmap.createBitmap(240, height, Bitmap.Config.ARGB_8888).also {
        Canvas(it).drawRoundRect(0f, 0f, 240f, height.toFloat(), 16f, 16f, paint)
    }
}

internal fun WidgetView.cell(day: LocalDate, tasks: List<Task>): Bitmap {
    val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val focus = day == selected
    val accent = colors.primary.toArgb()
    val ink = if (focus) colors.onPrimary.toArgb() else colors.onBackground.toArgb()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textAlign = Paint.Align.CENTER
        isFakeBoldText = focus || day == data.today
    }
    if (focus) canvas.drawCircle(32f, 32f, 24f, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.5f
    if (day == data.today) {
        if (focus) paint.color = ink
        canvas.drawCircle(32f, 32f, if (focus) 22f else 24f, paint)
    }
    if (tasks.isNotEmpty() && options.indicator == Indicator.PROGRESS) {
        paint.color = colors.outline.toArgb()
        paint.strokeWidth = 3.5f
        canvas.drawCircle(32f, 32f, 29f, paint)
        paint.color = accent
        paint.strokeCap = Paint.Cap.ROUND
        val progress = tasks.count { it.completed }.toFloat() / tasks.size
        canvas.drawArc(3f, 3f, 61f, 61f, -90f, progress * 360f, false, paint)
    }
    paint.style = Paint.Style.FILL
    paint.color = ink
    paint.textSize = options.textSize * 1.75f
    val dots = tasks.isNotEmpty() && options.indicator == Indicator.DOTS
    val baseline = 32f - (paint.ascent() + paint.descent()) / 2 - if (dots) 4f else 0f
    canvas.drawText(day.dayOfMonth.toString(), 32f, baseline, paint)
    if (dots) {
        val categories = tasks.map { it.categoryId }.distinct().take(3)
        categories.forEachIndexed { i, id ->
            val x = 32f + 11f * (i - (categories.size - 1) / 2f)
            paint.color = ink
            canvas.drawCircle(x, 47f, 5f, paint)
            paint.color = data.categories.firstOrNull { it.id == id }?.color ?: accent
            canvas.drawCircle(x, 47f, 4f, paint)
        }
    }
    if (tasks.isNotEmpty() && options.indicator == Indicator.COUNT) {
        paint.color = if (focus) colors.onPrimary.toArgb() else accent
        canvas.drawCircle(52f, 11f, 11f, paint)
        paint.color = if (focus) accent else colors.onPrimary.toArgb()
        paint.textSize = if (tasks.size >= 10) 13f else 18f
        paint.isFakeBoldText = true
        val badge = if (tasks.size > 99) "99+" else tasks.size.toString()
        canvas.drawText(badge, 52f, 11f - (paint.ascent() + paint.descent()) / 2, paint)
    }
    return bitmap
}
