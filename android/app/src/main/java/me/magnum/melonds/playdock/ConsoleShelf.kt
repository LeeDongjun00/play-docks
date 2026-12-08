package me.magnum.melonds.playdock

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

internal class ConsoleShelf(
    context: Context,
    systems: List<SystemType>,
    onSelect: (SystemType) -> Unit
) : HorizontalScrollView(context) {

    private val row = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private val sheet = context.assets.open("playdock/console-shelf.png").use(BitmapFactory::decodeStream)
    private val tiles = systems.associateWith { console -> Tile(console, onSelect) }

    init {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
        overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
        addView(row, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        tiles.values.forEach { row.addView(it) }
        addOnLayoutChangeListener { _, left, _, right, _, previousLeft, _, previousRight, _ ->
            val width = right - left
            if (width == previousRight - previousLeft) return@addOnLayoutChangeListener
            val gap = dp(11)
            val tileWidth = ((width - gap * (tiles.size - 1)) / tiles.size).coerceIn(dp(132), dp(210))
            tiles.values.forEachIndexed { index, tile ->
                tile.layoutParams = LinearLayout.LayoutParams(tileWidth, LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = if (index < tiles.size - 1) gap else 0
                }
                tile.artwork.layoutParams.height = (tileWidth - dp(4)).coerceIn(dp(116), dp(164))
            }
        }
    }

    fun update(counts: Map<SystemType?, Int>, scanning: Boolean) {
        tiles.forEach { (console, tile) -> tile.showCount(counts[console] ?: 0, scanning) }
    }

    fun focusConsole(console: SystemType?) {
        if (console != null && !isInTouchMode) tiles[console]?.requestFocus()
    }

    private inner class Tile(
        private val console: SystemType,
        onSelect: (SystemType) -> Unit
    ) : LinearLayout(context) {
        private val consoleName = TextView(context).apply {
            text = console.title
            textSize = 14f
            setTextColor(0xfff4f6fc.toInt())
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            minLines = 2
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val gameCount = TextView(context).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xffa6b4c9.toInt())
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val artwork = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            sheet?.let { source ->
                val width = source.width / 3
                val height = source.height / 2
                setImageBitmap(Bitmap.createBitmap(source, (console.ordinal % 3) * width,
                    (console.ordinal / 3) * height, width, height))
            }
            background = shape(0xff253041.toInt(), 11)
            clipToOutline = true
        }

        init {
            orientation = VERTICAL
            isFocusable = true
            setPadding(dp(7), dp(7), dp(7), dp(8))
            setOnClickListener { onSelect(console) }
            addView(artwork, LayoutParams(LayoutParams.MATCH_PARENT, dp(120)))
            addView(consoleName, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            addView(gameCount, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            background = RippleDrawable(
                ColorStateList.valueOf(0x409deaf2),
                shape(0xff1c2737.toInt(), 15).apply {
                    setStroke(dp(1), 0xff33435a.toInt())
                },
                null
            )
        }

        fun showCount(count: Int, scanning: Boolean) {
            gameCount.text = if (scanning && count == 0) "확인 중…" else "게임 ${count}개"
            contentDescription = console.title + ", " + gameCount.text
        }
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
}
