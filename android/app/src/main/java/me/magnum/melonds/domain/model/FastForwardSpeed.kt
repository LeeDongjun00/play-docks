package me.magnum.melonds.domain.model

import java.math.BigDecimal

object FastForwardSpeed {
    /** Exact decimal validation prevents quietly rounding a mistyped setting. */
    fun parse(text: String): String? {
        val normalized = text.trim().replace(',', '.')
        if (!normalized.matches(Regex("[0-9]+(?:\\.[0-9]+)?"))) return null
        val value = normalized.toBigDecimalOrNull()?.stripTrailingZeros() ?: return null
        if (value < BigDecimal("0.1") || value > BigDecimal("100") || value.scale() > 1) return null
        return value.setScale(1).toPlainString()
    }

    fun stored(text: String?): Float = if (text == "-1") -1f else parse(text.orEmpty())?.toFloat() ?: -1f
}

/** Runtime selection never writes the persisted default speed. */
class FastForwardState {
    var selectedInput: Input? = null
        private set
    val enabled get() = selectedInput != null
    val multiplierOverride: Float get() = when (selectedInput) {
        Input.FAST_FORWARD_2X -> 2f
        Input.FAST_FORWARD_3X -> 3f
        Input.FAST_FORWARD_4X -> 4f
        Input.FAST_FORWARD_5X -> 5f
        else -> 0f // Native engine uses the configured default.
    }

    fun press(input: Input) {
        require(input in listOf(Input.FAST_FORWARD, Input.FAST_FORWARD_2X, Input.FAST_FORWARD_3X, Input.FAST_FORWARD_4X, Input.FAST_FORWARD_5X))
        selectedInput = if (selectedInput == input) null else input
    }
}
