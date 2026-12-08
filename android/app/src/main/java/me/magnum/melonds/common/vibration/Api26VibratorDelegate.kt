package me.magnum.melonds.common.vibration

import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.O)
class Api26VibratorDelegate(private val vibrator: Vibrator) : VibratorDelegate {
    private val amplitudeSupported by lazy { vibrator.hasAmplitudeControl() }
    private val clickSupported by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.arePrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK).all { it }
    }
    private val tickSupported by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.arePrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK).all { it }
    }
    private var cachedStrength = -1
    private var pressEffect: VibrationEffect? = null
    private var releaseEffect: VibrationEffect? = null

    override fun supportsVibration() = vibrator.hasVibrator()
    override fun supportsVibrationAmplitude() = amplitudeSupported

    override fun vibrate(duration: Int, amplitude: Int) {
        vibrator.vibrate(VibrationEffect.createOneShot(duration.toLong(), amplitude))
    }

    override fun vibrateButton(strength: Int, released: Boolean) {
        val bounded = strength.coerceIn(0, 100)
        // Guard before creating an effect: amplitude zero is not a weak click, it is OFF.
        if (bounded == 0 || !supportsVibration()) return
        if (cachedStrength != bounded) {
            pressEffect = buttonEffect(bounded, false)
            releaseEffect = buttonEffect(bounded, true)
            cachedStrength = bounded
        }
        val effect = (if (released) releaseEffect else pressEffect) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            vibrator.vibrate(effect, attributes)
        }
    }

    private fun buttonEffect(strength: Int, released: Boolean): VibrationEffect {
        if (amplitudeSupported) {
            // Use explicit amplitude and pulse width. Vendor primitive scale may have little effect.
            val pulse = ButtonHapticProfile.waveform(strength, released)
            return VibrationEffect.createWaveform(pulse.timings, pulse.amplitudes, -1)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (if (released) tickSupported else clickSupported)) {
            val primitive = if (released) VibrationEffect.Composition.PRIMITIVE_TICK else VibrationEffect.Composition.PRIMITIVE_CLICK
            return VibrationEffect.startComposition().addPrimitive(primitive, ButtonHapticProfile.scale(strength, released)).compose()
        }
        return VibrationEffect.createOneShot(
            (ButtonHapticProfile.holdDuration(strength, released) + 3).toLong(), VibrationEffect.DEFAULT_AMPLITUDE,
        )
    }

    override fun startVibrating() {
        val vibrationPattern = longArrayOf(0, 100)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val effect = VibrationEffect.createRepeatingEffect(VibrationEffect.createWaveform(vibrationPattern, -1))
            vibrator.vibrate(effect)
        } else {
            vibrator.vibrate(vibrationPattern, 1)
        }
    }

    override fun stopVibrating() { vibrator.cancel() }
}
