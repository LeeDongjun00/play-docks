package me.magnum.melonds.playdock

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.core.graphics.drawable.DrawableCompat
import me.magnum.melonds.R

internal enum class GameFilter(val title: String, val icon: Int) {
    ALL("전체", R.drawable.ic_library_all),
    FAVORITES("즐겨찾기", R.drawable.ic_library_favorite),
    RECENT("최근", R.drawable.ic_library_recent),
}

internal class LibraryFilters(context: Context, onSelect: (GameFilter) -> Unit) : RadioGroup(context) {
    private val entries = GameFilter.entries.associateWith(::createTab)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = context.roundedBackground(0xff121c2b.toInt(), 24).apply {
            setStroke(context.dp(1), 0xff314358.toInt())
        }
        setPadding(context.dp(4), context.dp(3), context.dp(4), context.dp(3))
        entries.values.forEach { addView(it, LayoutParams(LayoutParams.WRAP_CONTENT, context.dp(42))) }
        setOnCheckedChangeListener { _, id ->
            entries.entries.firstOrNull { it.value.id == id }?.let { onSelect(it.key) }
        }
    }

    fun show(filter: GameFilter) = check(entries.getValue(filter).id)

    private fun createTab(filter: GameFilter) = RadioButton(context).apply {
        id = View.generateViewId()
        text = filter.title
        textSize = 13f
        isAllCaps = false
        isSingleLine = true
        buttonDrawable = null
        gravity = Gravity.CENTER
        minWidth = 0
        minimumWidth = 0
        minimumHeight = 0
        val checked = intArrayOf(android.R.attr.state_checked)
        val focused = intArrayOf(android.R.attr.state_focused)
        val tint = ColorStateList(arrayOf(checked, intArrayOf()), intArrayOf(0xffa9eff4.toInt(), 0xffa8b9cf.toInt()))
        setTextColor(tint)
        context.getDrawable(filter.icon)?.mutate()?.let { icon ->
            DrawableCompat.setTintList(icon, tint)
            setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null)
        }
        compoundDrawablePadding = context.dp(6)
        val surface = StateListDrawable().apply {
            addState(checked, context.roundedBackground(0xff263d50.toInt(), 20))
            addState(focused, context.roundedBackground(0xff1d3043.toInt(), 20))
            addState(intArrayOf(), context.roundedBackground(Color.TRANSPARENT, 20))
        }
        background = RippleDrawable(ColorStateList.valueOf(0x359deaf2), surface, context.roundedBackground(Color.WHITE, 20))
        setPadding(context.dp(11), 0, context.dp(11), 0)
    }
}
