package me.magnum.melonds.ui.emulator.input

import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.domain.model.layout.LayoutComponent
import org.junit.Assert.*
import org.junit.Test

class FrontendInputHandlerTest {
    private class RecordingHandler : FrontendInputHandler() {
        val actions = mutableListOf<String>()
        override fun onPausePressed() { actions += "pause" }
        override fun onFastForwardPressed() { actions += "fastForward" }
        override fun onMicrophonePressed() { actions += "microphone" }
        override fun onSoftInputTogglePressed() { actions += "softInput" }
        override fun onResetPressed() { actions += "reset" }
        override fun onSwapScreens() { actions += "swap" }
        override fun onQuickSave() { actions += "save" }
        override fun onQuickLoad() { actions += "load" }
        override fun onRewind() { actions += "rewind" }
        override fun onReturnToMain() { actions += "home" }
        override fun onCheatMenu() { actions += "cheats" }
    }

    @Test fun `home component dispatches one frontend action on press and none on release`() {
        val handler = RecordingHandler()
        val input = LayoutComponent.BUTTON_RETURN_TO_MAIN.matchingInputs.single()
        assertFalse(input.isSystemInput)
        handler.onKeyPress(input)
        handler.onKeyReleased(input)
        assertEquals(listOf("home"), handler.actions)
    }

    @Test fun `DS controls cannot dispatch main screen navigation`() {
        val handler = RecordingHandler()
        for (input in Input.entries.filter { it.isSystemInput }) {
            handler.onKeyPress(input)
            handler.onKeyReleased(input)
        }
        assertTrue(handler.actions.isEmpty())
        handler.onKeyPress(Input.PAUSE)
        assertEquals(listOf("pause"), handler.actions)
    }

    @Test fun `pokeball component opens cheats only on the press`() {
        val handler = RecordingHandler()
        val input = LayoutComponent.BUTTON_CHEAT_MENU.matchingInputs.single()
        assertEquals(Input.CHEAT_MENU, input)
        assertFalse(input.isSystemInput)
        handler.onKeyPress(input)
        handler.onKeyReleased(input)
        assertEquals(listOf("cheats"), handler.actions)
    }
}
