package me.magnum.melonds.playdock

import android.content.Context
import android.graphics.RectF

internal enum class GameBoyPart(val title: String, val x: Float, val y: Float, val mask: Int = 0) {
    SCREEN("게임 화면", .5f, .5f), PAD("방향키", .12f, .63f),
    A("A", .93f, .56f, 1 shl 8), B("B", .83f, .72f, 1),
    SELECT("SELECT", .35f, .89f, 1 shl 2), START("START", .65f, .89f, 1 shl 3),
    L("L", .09f, .20f, 1 shl 10), R("R", .91f, .20f, 1 shl 11)
}

internal data class Placement(val x: Float, val y: Float, val scale: Float)

internal class GameBoyLayout(context: Context, val system: SystemType) {
    private val prefs = context.getSharedPreferences("mgba-layout-" + system.name, Context.MODE_PRIVATE)
    val parts = GameBoyPart.entries.filter {
        system == SystemType.GBA || it != GameBoyPart.L && it != GameBoyPart.R
    }
    private val positions = mutableMapOf<GameBoyPart, Placement>()

    init { reload() }
    fun reload() = parts.forEach { part ->
        this[part] = Placement(prefs.getFloat("${part.name}.x", part.x), prefs.getFloat("${part.name}.y", part.y),
            prefs.getFloat("${part.name}.scale", 1f))
    }

    operator fun get(part: GameBoyPart) = positions.getValue(part)
    operator fun set(part: GameBoyPart, placement: Placement) {
        positions[part] = Placement(placement.x.coerceIn(0f, 1f), placement.y.coerceIn(0f, 1f),
            placement.scale.coerceIn(.5f, 1.5f))
    }

    fun reset() = parts.forEach { positions[it] = Placement(it.x, it.y, 1f) }
    fun save() {
        val editor = prefs.edit()
        positions.forEach { (part, p) ->
            editor.putFloat("${part.name}.x", p.x).putFloat("${part.name}.y", p.y)
                .putFloat("${part.name}.scale", p.scale)
        }
        editor.apply()
    }

    fun bounds(part: GameBoyPart, width: Int, height: Int, density: Float, rect: RectF,
               aspect: Float = if (system == SystemType.GBA) 240f / 160 else 160f / 144) {
        val p = this[part]
        val halfWidth: Float
        val halfHeight: Float
        if (part == GameBoyPart.SCREEN) {
            halfWidth = minOf(width * .76f, height * aspect).times(p.scale)
                .coerceAtMost(minOf(width.toFloat(), height * aspect)) / 2
            halfHeight = halfWidth / aspect
        } else {
            val radius = minOf(39f * density, width * .065f, height * .12f) * p.scale
            halfWidth = minOf(radius * (if (part == GameBoyPart.PAD) 2.25f else 1f), minOf(width, height) / 2f)
            halfHeight = halfWidth
        }
        val cx = (p.x * width).coerceIn(halfWidth, maxOf(halfWidth, width - halfWidth))
        val cy = (p.y * height).coerceIn(halfHeight, maxOf(halfHeight, height - halfHeight))
        rect.set(cx - halfWidth, cy - halfHeight, cx + halfWidth, cy + halfHeight)
    }
}
