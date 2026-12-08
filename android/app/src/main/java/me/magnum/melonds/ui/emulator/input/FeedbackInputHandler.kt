package me.magnum.melonds.ui.emulator.input

import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator

abstract class FeedbackInputHandler(inputListener: IInputListener, private val enableHapticFeedback: Boolean, private val touchVibrator: TouchVibrator) : BaseInputHandler(inputListener) {
    enum class HapticFeedbackType { KEY_PRESS, KEY_RELEASE }

    protected fun performHapticFeedback(view: View, type: HapticFeedbackType) {
        if (enableHapticFeedback && view.isHapticFeedbackEnabled) {
            touchVibrator.performButtonHapticFeedback(type == HapticFeedbackType.KEY_RELEASE)
        }
    }
}
