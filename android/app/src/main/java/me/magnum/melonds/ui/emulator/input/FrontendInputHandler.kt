package me.magnum.melonds.ui.emulator.input

import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.domain.model.Point

abstract class FrontendInputHandler : IInputListener {
    override fun onKeyPress(key: Input) {
        when (key) {
            Input.PAUSE -> onPausePressed()
            Input.FAST_FORWARD_2X -> onFixedFastForwardPressed(key)
            Input.FAST_FORWARD_3X -> onFixedFastForwardPressed(key)
            Input.FAST_FORWARD_4X -> onFixedFastForwardPressed(key)
            Input.FAST_FORWARD_5X -> onFixedFastForwardPressed(key)
            Input.FAST_FORWARD -> onFastForwardPressed()
            Input.MICROPHONE -> onMicrophonePressed()
            Input.TOGGLE_SOFT_INPUT -> onSoftInputTogglePressed()
            Input.RESET -> onResetPressed()
            Input.SWAP_SCREENS -> onSwapScreens()
            Input.QUICK_SAVE -> onQuickSave()
            Input.QUICK_LOAD -> onQuickLoad()
            Input.REWIND -> onRewind()
            Input.RETURN_TO_MAIN -> onReturnToMain()
            Input.CHEAT_MENU -> onCheatMenu()
            else -> {}
        }
    }

    override fun onKeyReleased(key: Input) {
    }

    override fun onTouch(point: Point) {
    }

    abstract fun onPausePressed()
    open fun onFixedFastForwardPressed(input: Input) {}
    abstract fun onFastForwardPressed()
    abstract fun onMicrophonePressed()
    abstract fun onSoftInputTogglePressed()
    abstract fun onResetPressed()
    abstract fun onSwapScreens()
    abstract fun onQuickSave()
    abstract fun onQuickLoad()
    abstract fun onRewind()
    abstract fun onReturnToMain()
    abstract fun onCheatMenu()
}
