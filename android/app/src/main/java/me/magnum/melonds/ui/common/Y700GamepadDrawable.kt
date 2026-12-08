package me.magnum.melonds.ui.common

import android.graphics.*
import android.graphics.drawable.Drawable

/** Original square hit areas and diamond centers are preserved. */
class Y700GamepadDrawable(private val dpad: Boolean) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cross = Path().apply {
        moveTo(36f, 4f); lineTo(64f, 4f); lineTo(64f, 36f); lineTo(96f, 36f)
        lineTo(96f, 64f); lineTo(64f, 64f); lineTo(64f, 94f); lineTo(36f, 94f)
        lineTo(36f, 64f); lineTo(4f, 64f); lineTo(4f, 36f); lineTo(36f, 36f); close()
    }
    private val rounding = CornerPathEffect(2f)
    private val face = LinearGradient(0f, 4f, 0f, 96f, intArrayOf(0xff4b535f.toInt(), 0xff303640.toInt(), 0xff1b2028.toInt()), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
    private val edge = LinearGradient(0f, 0f, 0f, 100f, 0xff929aa5.toInt(), 0xff11151b.toInt(), Shader.TileMode.CLAMP)
    private val cap = LinearGradient(0f, -17f, 0f, 17f, intArrayOf(0xff525b68.toInt(), 0xff343b47.toInt(), 0xff232932.toInt()), null, Shader.TileMode.CLAMP)
    private val capEdge = LinearGradient(0f, -17f, 0f, 17f, 0xffa1a9b3.toInt(), 0xff232a34.toInt(), Shader.TileMode.CLAMP)
    private val dish = RadialGradient(49f, 48f, 11f, intArrayOf(0xff181d25.toInt(), 0xff313944.toInt(), 0xff46505c.toInt()), null, Shader.TileMode.CLAMP)
    private val triangle = Path().apply { moveTo(50f, 12f); lineTo(46f, 18f); lineTo(54f, 18f); close() }
    private val labels = arrayOf("X", "Y", "B", "A")
    private val centers = arrayOf(50f to 18f, 18f to 50f, 50f to 82f, 82f to 50f)
    private val directionBits = intArrayOf(1, 8, 4, 2)
    private var pressedMask = 0
    private var opacity = 255
    private var filter: ColorFilter? = null

    fun setPressedDirections(top: Boolean, left: Boolean, bottom: Boolean, right: Boolean) {
        val mask = (if (top) 1 else 0) or (if (left) 2 else 0) or (if (bottom) 4 else 0) or (if (right) 8 else 0)
        if (mask != pressedMask) { pressedMask = mask; invalidateSelf() }
    }
    private fun ink(color: Int, shader: Shader? = null, stroke: Float = 0f) {
        paint.color = color; paint.alpha = Color.alpha(color) * opacity / 255
        paint.colorFilter = filter; paint.shader = shader
        paint.style = if (stroke == 0f) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = stroke; paint.pathEffect = null
    }
    override fun draw(canvas: Canvas) {
        val save = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(bounds.width() / 100f, bounds.height() / 100f)
        if (dpad) drawCross(canvas) else centers.forEachIndexed { i, (x, y) -> drawButton(canvas, i, x, y) }
        canvas.restoreToCount(save)
    }
    private fun drawCross(canvas: Canvas) {
        ink(0xb8000000.toInt(), stroke = 4f); paint.pathEffect = rounding
        canvas.drawPath(cross, paint)
        canvas.save(); canvas.translate(0f, 3f)
        ink(0xff080b10.toInt()); paint.pathEffect = rounding; canvas.drawPath(cross, paint)
        canvas.restore()
        canvas.save(); canvas.translate(0f, if (pressedMask != 0) 1.5f else 0f)
        ink(Color.WHITE, face); paint.pathEffect = rounding; canvas.drawPath(cross, paint)
        ink(Color.WHITE, edge, .9f); paint.pathEffect = rounding; canvas.drawPath(cross, paint)
        ink(Color.WHITE, dish); canvas.drawCircle(50f, 49f, 10f, paint)
        ink(0xff141a22.toInt(), stroke = .6f); canvas.drawCircle(50f, 49f, 10f, paint)
        for (i in 0..3) {
            canvas.save(); canvas.rotate(i * 90f, 50f, 49f)
            ink(if (pressedMask and directionBits[i] != 0) 0xff8be6d5.toInt() else 0xff9ba5b1.toInt())
            canvas.drawPath(triangle, paint)
            for (y in 25..29 step 4) {
                ink(0xff161c24.toInt(), stroke = .8f); canvas.drawLine(43f, y.toFloat(), 57f, y.toFloat(), paint)
                ink(0x406f7a87, stroke = .6f); canvas.drawLine(43f, y + .8f, 57f, y + .8f, paint)
            }
            canvas.restore()
        }
        canvas.restore()
    }
    private fun drawButton(canvas: Canvas, index: Int, x: Float, y: Float) {
        val pressed = pressedMask and (1 shl index) != 0
        canvas.save(); canvas.translate(x, y)
        ink(0xb0000000.toInt()); canvas.drawCircle(0f, 1f, 17.8f, paint)
        ink(0xff080b10.toInt()); canvas.drawCircle(0f, 1.5f, 16.5f, paint)
        ink(0xff10151d.toInt()); canvas.drawCircle(0f, 1.7f, 15.4f, paint)
        canvas.translate(0f, if (pressed) .8f else -1.5f)
        ink(Color.WHITE, cap); canvas.drawCircle(0f, 0f, 15.3f, paint)
        ink(Color.WHITE, capEdge, .6f); canvas.drawCircle(0f, 0f, 15.1f, paint)
        ink(0x305a6574, stroke = .4f); canvas.drawCircle(0f, 0f, 13.7f, paint)
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        paint.textAlign = Paint.Align.CENTER; paint.textSize = 14f
        val baseline = -(paint.ascent() + paint.descent()) / 2
        ink(0xff111720.toInt()); canvas.drawText(labels[index], 0f, baseline + .6f, paint)
        ink(if (pressed) 0xffa8ffec.toInt() else if (index == 3) 0xff8ed4c8.toInt() else 0xffe5e9ed.toInt())
        canvas.drawText(labels[index], 0f, baseline, paint)
        canvas.restore()
    }
    override fun setAlpha(alpha: Int) { opacity = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { filter = colorFilter; invalidateSelf() }
    @Suppress("DEPRECATION") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
