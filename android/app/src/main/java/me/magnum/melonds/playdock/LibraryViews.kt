package me.magnum.melonds.playdock

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView

internal fun Context.libraryLabel(text: String, size: Int, bold: Boolean = false) = TextView(this).apply {
    this.text = text
    textSize = size.toFloat()
    setTextColor(if (bold) 0xffeef8f6.toInt() else 0xffb6ccca.toInt())
    if (bold) setTypeface(typeface, Typeface.BOLD)
}

internal fun Context.libraryIconButton(
    icon: Int,
    tint: Int = 0xffdce8fa.toInt(),
    fill: Int = Color.TRANSPARENT,
    surfaceInset: Int = 0,
) = ImageButton(this).apply {
    setImageResource(icon)
    imageTintList = ColorStateList.valueOf(tint)
    scaleType = ImageView.ScaleType.CENTER
    val surface = RippleDrawable(ColorStateList.valueOf(0x38a9e4ee),
        if (fill == Color.TRANSPARENT) null else roundedBackground(fill, 10),
        roundedBackground(Color.WHITE, 10))
    background = if (surfaceInset == 0) surface else InsetDrawable(surface, dp(surfaceInset))
    setPadding(0, 0, 0, 0)
    isFocusable = true
}

internal fun Context.roundedBackground(color: Int, radius: Int) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
}

internal fun Context.dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
