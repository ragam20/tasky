package com.ra.tasky.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.ra.tasky.features.settings.model.Theme
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Draw in a 1000-unit wide viewport. Thumbnails, home widgets and the app share the same art.
fun backgroundBitmap(theme: Theme, index: Int, width: Int, height: Int): Bitmap {
    val selected = if (index in 0..4) index else 0
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(themeColors(theme, selected).background.toArgb())
    val scale = width / 1000f
    canvas.scale(scale, scale)
    val scene = Scene(canvas, height / scale, selected)
    when (theme) {
        Theme.SCI_FI -> scene.sky()
        Theme.PAPER -> scene.paper()
        Theme.NATURE -> scene.landscape()
        Theme.MINIMAL -> scene.minimal()
        Theme.JAPANESE -> scene.japan()
    }
    return bitmap
}

private class Scene(val canvas: Canvas, val h: Float, val index: Int) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val random = Random(index + 143)

    private fun ink(argb: Long, stroke: Float = 0f) = paint.apply {
        shader = null
        color = argb.toInt()
        style = if (stroke == 0f) Paint.Style.FILL else Paint.Style.STROKE
        strokeWidth = stroke
    }

    private fun gradient(from: Long, to: Long, bottom: Float = h) {
        ink(0xFFFFFFFF).shader = LinearGradient(
            0f, 0f, 0f, bottom, from.toInt(), to.toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 1000f, bottom, paint)
    }

    private fun glow(x: Float, y: Float, r: Float, color: Long) {
        ink(0xFFFFFFFF).shader = RadialGradient(
            x, y, r, color.toInt(), (color and 0xFFFFFF).toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r, paint)
    }

    private fun polygon(color: Long, vararg points: Int) {
        val path = Path()
        path.moveTo(points[0].toFloat(), points[1].toFloat())
        for (i in 2 until points.size step 2) path.lineTo(points[i].toFloat(), points[i + 1].toFloat())
        path.close()
        canvas.drawPath(path, ink(color))
    }

    fun sky() {
        gradient(0xFF132744, 0xFF08111F, 850f)
        repeat(550) {
            val x = random.nextFloat() * 1000
            val y = random.nextFloat() * h
            val radius = random.nextFloat() * 1.8f + .5f
            canvas.drawCircle(x, y, radius, ink(if (y < 650) 0x989ADBF7 else 0x4173A7DC))
            if (it % 14 == 0) glow(x, y, radius * 5, 0x7FD1F6FF)
        }
        canvas.save()
        canvas.translate(728f, 225f)
        canvas.rotate(-21f)
        when (index) {
            0 -> {
                glow(0f, 0f, 330f, 0x785361CB)
                canvas.scale(1f, .44f)
                glow(0f, 0f, 420f, 0x781FAECA)
                repeat(2100) { i ->
                    val distance = random.nextFloat() * 325f
                    val angle = i % 3 * 2.0944f + distance / 82 + random.nextFloat() * .75f
                    val r = distance + random.nextFloat() * 48
                    canvas.drawCircle(
                        cos(angle) * r, sin(angle) * r, random.nextFloat() * 3f + .7f,
                        ink(if (i % 2 == 0) 0x709DAAFC else 0x7469D9F8)
                    )
                }
                glow(0f, 0f, 145f, 0xB0C3FBFF)
                glow(0f, 0f, 60f, 0xC9FFF2DF)
            }
            1 -> {
                glow(0f, 0f, 340f, 0x6F02759D)
                canvas.drawCircle(0f, 0f, 138f, ink(0x4B91E7FF, 12f))
                canvas.drawCircle(0f, 0f, 168f, ink(0x4B91E7FF, 1.6f))
                canvas.drawRect(-215f, -7f, 215f, 7f, ink(0xFF6D97B9))
                for (x in listOf(-210f, -136f, 80f, 154f)) {
                    canvas.drawRect(x, -102f, x + 56, 102f, ink(0xFF1C416B))
                    canvas.drawRect(x, -102f, x + 56, 102f, ink(0xAC98D7EE, 3f))
                    for (i in -4..4) canvas.drawLine(x, i * 22f, x + 56, i * 22f, ink(0xAA759ECE, 2f))
                }
                canvas.drawRoundRect(-32f, -90f, 32f, 90f, 20f, 20f, ink(0xFF7E9FBF))
                canvas.drawCircle(0f, 0f, 44f, ink(0xFF143448))
                canvas.drawCircle(0f, 0f, 31f, ink(0xFF75CEED, 4f))
            }
            2 -> {
                glow(0f, 0f, 267f, 0xA94C6CD5)
                canvas.drawOval(-310f, -64f, 310f, 64f, ink(0x9CA7ABEE, 21f))
                ink(0xFFFFFFFF).shader = RadialGradient(
                    -73f, -119f, 255f, 0xFF84DDF4.toInt(), 0xFF111C39.toInt(), Shader.TileMode.CLAMP
                )
                canvas.drawCircle(0f, 0f, 159f, paint)
                for (d in 0..3) {
                    val w = 276f + d * 19
                    val r = 54f + d * 6
                    canvas.drawArc(-w, -r, w, r, 0f, 180f, false, ink(0xADAEBCEF, if (d == 2) 20f else 3f))
                }
            }
            3 -> repeat(80) {
                val x = random.nextFloat() * 860 - 550
                val y = sin(x / 115) * 80 + random.nextFloat() * 240 - 120
                glow(x, y, random.nextFloat() * 170 + 38, if (it % 3 == 0) 0x334BCFFF else 0x238447DF)
            }
            4 -> {
                glow(0f, 0f, 235f, 0xFF57A5E3)
                canvas.drawCircle(0f, 0f, 121f, ink(0xFFADE8FB))
                canvas.drawCircle(-4f, 3f, 124f, ink(0xFF060F1E))
                glow(86f, -87f, 49f, 0xB2D7F6FF)
            }
        }
        canvas.restore()
        gradient(0x7008111F, 0x0008111F, 600f)
    }

    fun paper() {
        if (index == 1) gradient(0xFFE1CAA6, 0xFFEFDDBB)
        if (index == 3) {
            gradient(0xFFE8D3AE, 0xFFFFF5E4)
            repeat(8) { canvas.drawCircle(790f, 223f, 135f + it, ink(0x0D8E5221, 2f)) }
            glow(760f, 80f, 270f, 0x2E95601F)
        }
        if (index == 4) return
        repeat(3900) {
            val x = random.nextFloat() * 1000
            val y = random.nextFloat() * h
            canvas.drawLine(x, y, x + random.nextFloat() * 8, y - 3, ink(0x14815A37, 1.8f))
        }
        if (index == 0 || index == 2) {
            val gap = if (index == 0) 70 else 46
            for (y in gap..h.toInt() step gap) canvas.drawLine(0f, y.toFloat(), 1000f, y.toFloat(), ink(0x26857554, 1.6f))
            if (index == 0) canvas.drawLine(93f, 0f, 93f, h, ink(0x499A4642, 2f))
            else for (x in gap..1000 step gap) canvas.drawLine(x.toFloat(), 0f, x.toFloat(), h, ink(0x26857554, 1.6f))
        }
    }

    fun landscape() {
        gradient(0xFF214839, 0xFF10271F, 950f)
        if (index == 4) {
            repeat(175) {
                val x = random.nextFloat() * 1000
                val y = random.nextFloat() * h
                canvas.drawLine(x, y, x - 17, y + 55, ink(0x2168D4A5, 2.8f))
            }
            return
        }
        glow(730f, 230f, 340f, 0x5DBAD180)
        canvas.drawCircle(730f, 230f, 89f, ink(0x87CCE29F))
        if (index == 1 || index == 3) {
            polygon(0xFF346554, 0, 330, 233, 185, 430, 335, 627, 136, 790, 258, 910, 180, 1000, 285, 1000, 448, 0, 448)
            polygon(0xFF6B9380, 530, 234, 627, 136, 749, 228, 628, 183, 600, 215, 606, 198)
        }
        for (row in 0..2) {
            val path = Path()
            for (x in 0..1000 step 5) {
                val y = 360f + row * 72 + sin(x / 120f + row * 4f) * 48 + cos(x / 80f - row) * 16
                if (x == 0) path.moveTo(0f, y) else path.lineTo(x.toFloat(), y)
                if (index == 0 && x % 25 == 0) {
                    val top = y.toInt() - random.nextInt(60, 215)
                    polygon(0xFF163528, x - 29, y.toInt(), x, top, x + 29, y.toInt())
                }
            }
            path.lineTo(1000f, 700f)
            path.lineTo(0f, 700f)
            path.close()
            val color = if (index == 2) 0xFF448B87 else 0xFF305B48
            canvas.drawPath(path, ink(listOf(color, 0xFF1C453D, 0xFF10271F)[row]))
        }
        if (index == 2 || index == 3) {
            repeat(80) {
                val x = random.nextFloat() * 1000
                val y = random.nextFloat() * 188 + 386
                canvas.drawLine(x, y, x + random.nextFloat() * 108, y, ink(0x2EAFE5D1, 2.2f))
            }
        }
        gradient(0x4810271F, 0x0010271F, 500f)
    }

    fun minimal() {
        when (index) {
            0 -> canvas.drawColor(0xFFFFFFFF.toInt())
            1 -> gradient(0xFF070708, 0xFF191B1E)
            2 -> gradient(0xFFDDE0E4, 0xFFF2F3F5)
            3 -> gradient(0xFFEDE5D6, 0xFFFAF6EF)
            4 -> {
                gradient(0xFFE5DEF7, 0xFFC7ECE9)
                glow(800f, 130f, 660f, 0xE8FCD8DA)
            }
        }
    }

    fun japan() {
        gradient(0xFFFFF6F0, 0xFFF7E9E9, 650f)
        canvas.drawCircle(760f, 222f, 110f, ink(0x60E95A61))
        when (index) {
            0 -> {
                polygon(0x746C3A46, 1000, 31, 649, 192, 423, 223, 643, 177, 1000, 0)
                polygon(0x696C3A46, 883, 62, 802, 286, 863, 70)
                repeat(105) {
                    val x = random.nextFloat() * 568 + 430
                    val y = (1000 - x) * .38f + random.nextFloat() * 155 - 35
                    val size = random.nextFloat() * 17 + 6
                    for (i in 0..4) canvas.drawCircle(
                        x + cos(i * 1.257f) * size, y + sin(i * 1.257f) * size,
                        size * .72f, ink(if (it % 2 == 0) 0x83F195AD else 0x92FFCED3)
                    )
                    canvas.drawCircle(x, y, size * .22f, ink(0x99B54D64))
                }
                repeat(55) {
                    val x = random.nextFloat() * 1000
                    val y = random.nextFloat() * h
                    canvas.drawOval(x, y, x + 19, y + 10, ink(0x6CF399AE))
                }
            }
            1 -> {
                polygon(0xFFCFBECA, 0, 428, 356, 327, 578, 160, 684, 160, 872, 316, 1000, 369, 1000, 518, 0, 518)
                polygon(0xFFFFF7F5, 456, 251, 578, 160, 684, 160, 817, 271, 674, 209, 621, 265, 636, 206, 532, 254, 554, 215)
            }
            2 -> {
                canvas.drawLine(739f, 42f, 739f, 410f, ink(0xAD703246, 5f))
                for (i in 0..3) {
                    val y = 109 + i * 72
                    val w = 107 + i * 28
                    canvas.drawRect(739f - w / 2, y + 40f, 739f + w / 2, y + 112f, ink(0xFFDEA3AA))
                    polygon(0xFFAD737C, 739 - w, y + 28, 739 - w / 2, y + 30, 739, y, 739 + w / 2, y + 30, 739 + w, y + 28, 739 + w / 2, y + 57, 739 - w / 2, y + 57)
                }
            }
            3 -> for (i in 0..5) {
                val x = i * 191f + random.nextInt(80)
                for (y in 0..h.toInt() step 160) {
                    canvas.drawLine(x, y.toFloat(), x, y + 152f, ink(0x3074946A, 28f))
                    canvas.drawLine(x, y.toFloat(), x + 107, y - 48f, ink(0x41729469, 5f))
                    canvas.drawOval(x + 55f, y - 53f, x + 151, y - 34f, ink(0x42729469))
                }
            }
            4 -> {
                for (x in -80..1100 step 195) {
                    val top = 195 + random.nextInt(136)
                    canvas.drawRect(x.toFloat(), top + 55f, x + 190f, 450f, ink(0xFFEACED0))
                    polygon(0xFFC69197, x - 12, top + 74, x + 88, top, x + 204, top + 74)
                    canvas.drawRoundRect(x + 19f, top + 78f, x + 54f, top + 139f, 14f, 14f, ink(0xFFE89A95))
                }
            }
        }
        if (index != 3) gradient(0x00F7E9E9, 0xFFF7E9E9, 555f)
    }
}
