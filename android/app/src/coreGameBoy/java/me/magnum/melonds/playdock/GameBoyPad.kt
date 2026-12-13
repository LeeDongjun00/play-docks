package me.magnum.melonds.playdock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

internal class GameBoyPad(context: Context, private val layout: GameBoyLayout,
                          private val onKeys: ((Int) -> Unit)? = null,
                          private val onSelect: ((GameBoyPart) -> Unit)? = null) : View(context) {
    var selected = GameBoyPart.SCREEN
        set(value) { field = value; invalidate() }
    private val rect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var held = 0
    private var drag: GameBoyPart? = null
    private var offsetX = 0f
    private var offsetY = 0f

    private fun bounds(part: GameBoyPart) = layout.bounds(part, width, height, resources.displayMetrics.density, rect)

    override fun onDraw(canvas: Canvas) {
        for (part in layout.parts) {
            bounds(part)
            val cx = rect.centerX()
            val cy = rect.centerY()
            val radius = rect.width() / 2
            when (part) {
                GameBoyPart.SCREEN -> if (onSelect != null) {
                    paint.color = 0xff284052.toInt()
                    canvas.drawRect(rect, paint)
                    label(canvas, part.title, cx, cy, 16f * resources.displayMetrics.scaledDensity, Color.WHITE)
                }
                GameBoyPart.PAD -> {
                    val r = radius / 2.25f
                    circle(canvas, "▲", cx, cy - 1.25f*r, r, 1 shl 4)
                    circle(canvas, "▼", cx, cy + 1.25f*r, r, 1 shl 5)
                    circle(canvas, "◀", cx - 1.25f*r, cy, r, 1 shl 6)
                    circle(canvas, "▶", cx + 1.25f*r, cy, r, 1 shl 7)
                }
                else -> circle(canvas, part.title, cx, cy, radius, part.mask)
            }
            if (onSelect != null && selected == part) {
                paint.color = 0xff92e6d7.toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f * resources.displayMetrics.density
                canvas.drawRoundRect(rect, 8f, 8f, paint)
                paint.style = Paint.Style.FILL
            }
        }
    }

    private fun circle(canvas: Canvas, text: String, x: Float, y: Float, r: Float, mask: Int) {
        val pressed = held and mask != 0
        paint.color = if (pressed) 0xef9ae7d7.toInt() else 0xce30474a.toInt()
        canvas.drawCircle(x, y, r * .84f, paint)
        label(canvas, text, x, y, r * (if (text.length > 2) .35f else .56f), if (pressed) Color.BLACK else Color.WHITE)
    }

    private fun label(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int) {
        paint.color = color
        paint.textSize = size
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (onSelect != null) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    drag = layout.parts.asReversed().firstOrNull { bounds(it); rect.contains(event.x, event.y) }
                    drag?.let {
                        selected = it
                        offsetX = rect.centerX() - event.x
                        offsetY = rect.centerY() - event.y
                        onSelect.invoke(it)
                    }
                }
                MotionEvent.ACTION_MOVE -> drag?.let {
                    layout[it] = layout[it].copy(x = (event.x + offsetX) / width, y = (event.y + offsetY) / height)
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drag = null
            }
        } else {
            var mask = 0
            if (event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL) {
                for (i in 0 until event.pointerCount) {
                    if (event.actionMasked == MotionEvent.ACTION_POINTER_UP && i == event.actionIndex) continue
                    mask = mask or keyMask(event.getX(i), event.getY(i))
                }
            }
            held = mask
            onKeys?.invoke(mask)
            invalidate()
        }
        if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
        return true
    }

    private fun keyMask(x: Float, y: Float): Int {
        for (part in layout.parts.asReversed()) {
            if (part == GameBoyPart.SCREEN) continue
            bounds(part)
            if (!rect.contains(x, y)) continue
            val dx = x - rect.centerX()
            val dy = y - rect.centerY()
            val r = rect.width() / 2
            if (part == GameBoyPart.PAD) {
                val dead = r * .2f
                val horizontal = if (abs(dx) <= dead) 0 else if (dx < 0) 1 shl 6 else 1 shl 7
                val vertical = if (abs(dy) <= dead) 0 else if (dy < 0) 1 shl 4 else 1 shl 5
                return horizontal or vertical
            }
            if (dx * dx + dy * dy < r * r) return part.mask
        }
        return 0
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
