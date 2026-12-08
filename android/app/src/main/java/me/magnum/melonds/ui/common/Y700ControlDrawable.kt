package me.magnum.melonds.ui.common

import android.graphics.*
import android.graphics.drawable.Drawable

/** Shared physical keycap for shoulder keys, small system keys and utility buttons. */
class Y700ControlDrawable(
    private val icon: Drawable? = null,
    private val label: String? = null,
    private val shape: Shape = Shape.ROUND,
    private val active: Boolean? = null,
) : Drawable() {
    enum class Shape { ROUND, SHOULDER, PILL }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val face = LinearGradient(0f, 7f, 0f, 86f, intArrayOf(0xff555e6b.toInt(), 0xff303843.toInt(), 0xff202630.toInt()), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
    private val edge = LinearGradient(0f, 5f, 0f, 91f, 0xffa5aeba.toInt(), 0xff141b24.toInt(), Shader.TileMode.CLAMP)
    private var pressed = false
    private var opacity = 255
    private var filter: ColorFilter? = null
    override fun isStateful() = true
    override fun onStateChange(state: IntArray): Boolean {
        val value = android.R.attr.state_pressed in state
        if (pressed == value) return false
        pressed = value; invalidateSelf(); return true
    }
    private fun ink(color: Int, shader: Shader? = null, stroke: Float = 0f) {
        paint.color = color; paint.alpha = Color.alpha(color) * opacity / 255
        paint.shader = shader; paint.colorFilter = filter
        paint.style = if (stroke == 0f) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = stroke
    }
    private fun cap(canvas: Canvas, inset: Float, offset: Float) {
        when (shape) {
            Shape.ROUND -> canvas.drawCircle(50f, 47f + offset, 42f - inset, paint)
            Shape.SHOULDER -> canvas.drawRoundRect(4f + inset, 22f + inset + offset, 96f - inset, 75f - inset + offset, 14f, 14f, paint)
            Shape.PILL -> canvas.drawRoundRect(3f + inset, 29f + inset + offset, 97f - inset, 71f - inset + offset, 21f, 21f, paint)
        }
    }
    override fun draw(canvas: Canvas) {
        val save = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(bounds.width() / 100f, bounds.height() / 100f)
        ink(0xaa000000.toInt(), stroke = 3f); cap(canvas, 0f, 4f)
        ink(0xff090d13.toInt()); cap(canvas, 0f, 5f)
        ink(0xff141a22.toInt()); cap(canvas, .5f, 3f)
        canvas.translate(0f, if (pressed) 3f else 0f)
        ink(Color.WHITE, face); cap(canvas, 1f, 0f)
        ink(Color.WHITE, edge, .9f); cap(canvas, 1f, 0f)
        ink(0x45545f6e, stroke = .5f); cap(canvas, 3f, 0f)
        if (shape == Shape.SHOULDER) {
            for (x in 18..28 step 5) {
                ink(0xff161d27.toInt(), stroke = 1f)
                canvas.drawLine(x.toFloat(), 37f, x.toFloat(), 59f, paint)
            }
        }
        label?.let {
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = if (shape == Shape.SHOULDER) 27f else 17f
            val y = 49f - (paint.ascent() + paint.descent()) / 2
            ink(0xff111720.toInt()); canvas.drawText(it, 50f, y + .8f, paint)
            ink(if (pressed) 0xffb4ffef.toInt() else 0xffe3e8ed.toInt()); canvas.drawText(it, 50f, y, paint)
        }
        icon?.let {
            it.setBounds(31, 28, 69, 66); it.alpha = opacity; it.colorFilter = filter
            it.draw(canvas)
        }
        if (active != null) {
            ink(0xff111a21.toInt()); canvas.drawRoundRect(43f, 74f, 57f, 79f, 2.5f, 2.5f, paint)
            ink(if (active) 0xff7de4ca.toInt() else 0xff404b56.toInt())
            canvas.drawRoundRect(44f, 74.5f, 56f, 77.5f, 1.5f, 1.5f, paint)
        }
        canvas.restoreToCount(save)
    }
    override fun setAlpha(alpha: Int) { opacity = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { filter = colorFilter; invalidateSelf() }
    @Suppress("DEPRECATION") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
