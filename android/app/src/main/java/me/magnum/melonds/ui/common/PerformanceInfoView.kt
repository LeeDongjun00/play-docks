package me.magnum.melonds.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import me.magnum.melonds.R
import me.magnum.melonds.ui.emulator.model.PerformanceSnapshot
import kotlin.math.min

/** Display-only layout component; text scales to the user's chosen rectangle. */
class PerformanceInfoView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lines = emptyList<String>()
    private val density = resources.displayMetrics.density

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setText(context.getString(R.string.performance_diagnostics_waiting))
    }

    fun setText(text: String) {
        lines = text.lines()
        contentDescription = text
        invalidate()
    }

    fun updatePerformanceInfo(sample: PerformanceSnapshot?, requested: Boolean) {
        if (sample == null) {
            setText(context.getString(R.string.performance_diagnostics_waiting))
        } else {
            val target = if (sample.limited) sample.targetFps.toString() else context.getString(R.string.performance_unlimited)
            setText(context.getString(R.string.performance_diagnostics,
                sample.fps.toInt(), sample.actualSpeedMultiplier, target,
                context.getString(if (requested) R.string.on else R.string.off),
                context.getString(if (sample.engineFastForward) R.string.on else R.string.off),
                sample.processingMs, sample.hintMs, sample.limiterWaitMs, sample.otherMs))
        }
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0 || lines.isEmpty()) return
        val radius = min(8f * density, min(width, height) / 8f)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(215, 0, 0, 0)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = if (isSelected) 2f * density else density
        paint.color = if (isSelected) Color.rgb(87, 221, 202) else Color.rgb(62, 87, 108)
        val inset = paint.strokeWidth / 2
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius, radius, paint)

        val padding = min(8f * density, min(width, height) / 10f)
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.MONOSPACE
        paint.textSize = 16f * resources.displayMetrics.scaledDensity
        val maxLineWidth = lines.maxOf { paint.measureText(it) }.coerceAtLeast(1f)
        val baseLineHeight = (paint.descent() - paint.ascent()) * 1.12f
        val scale = min((width - padding * 2) / maxLineWidth, (height - padding * 2) / (baseLineHeight * lines.size))
        paint.textSize *= scale.coerceAtLeast(0.01f)
        paint.color = Color.WHITE
        val lineHeight = (paint.descent() - paint.ascent()) * 1.12f
        var y = padding - paint.ascent()
        for (line in lines) {
            canvas.drawText(line, padding, y, paint)
            y += lineHeight
        }
    }
}
