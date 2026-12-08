package me.magnum.melonds.common.vibration

import java.lang.reflect.Proxy
import me.magnum.melonds.domain.repositories.SettingsRepository
import org.junit.Assert.*
import org.junit.Test

class TouchVibratorTest {
    private class RecordingDelegate : VibratorDelegate {
        val pulses = mutableListOf<Pair<Int, Int>>()
        var cancellations = 0
        override fun supportsVibration() = true
        override fun supportsVibrationAmplitude() = true
        override fun vibrate(duration: Int, amplitude: Int) { pulses += duration to amplitude }
        override fun startVibrating() = Unit
        override fun stopVibrating() { cancellations++ }
    }

    private fun settings(strength: () -> Int) = Proxy.newProxyInstance(
        SettingsRepository::class.java.classLoader, arrayOf(SettingsRepository::class.java),
    ) { _, method, _ ->
        if (method.name == "getTouchHapticFeedbackStrength") strength()
        else error("Unexpected repository access: ${method.name}")
    } as SettingsRepository

    @Test fun `zero cancels preview and game press and release stay completely silent`() {
        val delegate = RecordingDelegate()
        val touch = TouchVibrator(delegate, settings { 0 }) { error("Zero must not enter the pulse scheduler") }
        touch.performTouchHapticFeedback(0)
        touch.performTouchHapticFeedback()
        touch.performButtonHapticFeedback(false)
        touch.performButtonHapticFeedback(true)
        assertTrue(delegate.pulses.isEmpty())
        assertEquals(2, delegate.cancellations)
    }

    @Test fun `preview and game read matching strengths and changes apply without recreating controls`() {
        var strength = 10
        var now = 100L
        val delegate = RecordingDelegate()
        val touch = TouchVibrator(delegate, settings { strength }) { now }
        touch.performTouchHapticFeedback()
        touch.performButtonHapticFeedback(false)
        assertEquals(delegate.pulses[0], delegate.pulses[1])
        strength = 100; now += 50
        touch.performButtonHapticFeedback(false)
        assertTrue(delegate.pulses.last().second > delegate.pulses.first().second * 10)
        strength = 0; now += 50
        val before = delegate.pulses.size
        touch.performButtonHapticFeedback(true)
        touch.performButtonHapticFeedback(false)
        assertEquals(before, delegate.pulses.size)
    }

    @Test fun `default delegate also rejects zero for legacy hardware`() {
        val delegate = RecordingDelegate()
        delegate.vibrateButton(0, false)
        delegate.vibrateButton(0, true)
        delegate.vibrateButton(-1, false)
        assertTrue(delegate.pulses.isEmpty())
    }
}
