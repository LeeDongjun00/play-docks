package me.magnum.melonds.common.vibration

import kotlin.math.pow
import kotlin.math.roundToInt

/** The entire 0..100 range is meaningful: zero is silent, with no minimum-strength offset. */
internal object ButtonHapticProfile {
    fun scale(strength: Int, released: Boolean): Float {
        val press = (strength.coerceIn(0, 100) / 100f).pow(1.4f)
        return if (released) press * 0.38f else press
    }

    fun peakAmplitude(strength: Int, released: Boolean): Int {
        if (strength <= 0) return 0
        return (scale(strength, released) * 255).roundToInt().coerceIn(1, 255)
    }

    fun holdDuration(strength: Int, released: Boolean): Int {
        val bounded = strength.coerceIn(0, 100)
        if (bounded == 0) return 0
        return if (released) 1 + 3 * bounded / 100 else 2 + 8 * bounded / 100
    }

    fun waveform(strength: Int, released: Boolean): ButtonHapticPulse {
        val peak = peakAmplitude(strength, released)
        if (peak == 0) return ButtonHapticPulse(longArrayOf(), intArrayOf())
        // A brief attack, press impulse, decay and explicit stop. Cache this per strength.
        return ButtonHapticPulse(
            longArrayOf(1, holdDuration(strength, released).toLong(), 2, 1),
            intArrayOf(peak / 3, peak, peak / 5, 0),
        )
    }
}

internal data class ButtonHapticPulse(val timings: LongArray, val amplitudes: IntArray)

internal class ButtonHapticGate {
    private var lastPress = -1L
    private var lastRelease = -1L

    fun reset() { lastPress = -1; lastRelease = -1 }

    fun accept(released: Boolean, now: Long): Boolean {
        if (released) {
            if (lastPress < 0 || now - lastPress < 35 || (lastRelease >= 0 && now - lastRelease < 20)) return false
            lastRelease = now
        } else {
            if (lastPress >= 0 && now - lastPress < 12) return false
            lastPress = now
        }
        return true
    }
}
