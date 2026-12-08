package me.magnum.melonds.playdock

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max

internal class HomeBackdrop(private val density: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val contours = Path()
    private var light: List<Shader> = emptyList()
    private var contourTint: Shader? = null

    override fun onBoundsChange(bounds: Rect) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        if (width <= 0 || height <= 0) return
        val radius = max(width, height)
        light = listOf(
            RadialGradient(width * .24f, height * .20f, radius * .64f,
                0xff182c47.toInt(), 0x00132942, Shader.TileMode.CLAMP),
            RadialGradient(width * .94f, height * .16f, radius * .38f,
                0x80633583, 0x00633583, Shader.TileMode.CLAMP),
            RadialGradient(width * .52f, height * 1.15f, radius * .63f,
                0xff153747.toInt(), 0x00153747, Shader.TileMode.CLAMP),
        )
        contourTint = LinearGradient(0f, 0f, width, 0f,
            intArrayOf(0x005886ac, 0x4562a5ce, 0x3c75bfca, 0x006ca3aa),
            floatArrayOf(0f, .25f, .7f, 1f), Shader.TileMode.CLAMP)
        contours.reset()
        for (line in 0..3) {
            val offset = line * height * .033f
            contours.moveTo(0f, height * .40f - offset)
            contours.cubicTo(width * .22f, height * .17f - offset, width * .67f, height * .10f - offset,
                width, height * .31f - offset)
            contours.moveTo(0f, height * .70f + offset)
            contours.cubicTo(width * .34f, height * .94f + offset, width * .75f, height * .89f + offset,
                width, height * .65f + offset)
        }
    }

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        paint.style = Paint.Style.FILL
        paint.color = 0xff0b101c.toInt()
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.color = Color.WHITE
        light.forEach { gradient ->
            paint.shader = gradient
            canvas.drawRect(0f, 0f, width, height, paint)
        }
        paint.shader = contourTint
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density * .65f
        canvas.drawPath(contours, paint)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = 0xff88bcd3.toInt()
        for (row in 0..4) {
            for (column in 0..8) {
                paint.alpha = 48 - (row + column) * 3
                val x = width * .085f + column * 12f * density
                val y = height * .20f + row * 12f * density
                canvas.drawCircle(x, y, density, paint)
                canvas.drawCircle(width - x, height - y, density, paint)
            }
        }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
