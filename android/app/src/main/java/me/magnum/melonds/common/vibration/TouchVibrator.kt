package me.magnum.melonds.common.vibration

import android.os.SystemClock
import me.magnum.melonds.domain.repositories.SettingsRepository

class TouchVibrator @JvmOverloads constructor(
    private val delegate: VibratorDelegate,
    private val settingsRepository: SettingsRepository,
    private val elapsedTime: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val buttonGate = ButtonHapticGate()

    fun supportsVibration() = delegate.supportsVibration()

    fun performTouchHapticFeedback() {
        performTouchHapticFeedback(settingsRepository.getTouchHapticFeedbackStrength())
    }

    /** Preview follows the same range as game controls; reaching zero stops the previous preview. */
    fun performTouchHapticFeedback(vibrationStrength: Int) {
        val strength = vibrationStrength.coerceIn(0, 100)
        if (strength == 0) stopTouchHapticFeedback()
        else delegate.vibrateButton(strength, false)
    }

    fun stopTouchHapticFeedback() {
        delegate.stopVibrating()
        buttonGate.reset()
    }

    fun performButtonHapticFeedback(released: Boolean) {
        // Read each time: moving the slider does not require recreating the game controls.
        val strength = settingsRepository.getTouchHapticFeedbackStrength().coerceIn(0, 100)
        if (strength == 0) { buttonGate.reset(); return }
        if (buttonGate.accept(released, elapsedTime())) delegate.vibrateButton(strength, released)
    }
}
