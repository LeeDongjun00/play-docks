package me.magnum.melonds.common.vibration

import org.junit.Assert.*
import org.junit.Test

class ButtonHapticProfileTest {
    @Test fun `zero and negative values produce no press or release pulse`() {
        for (strength in listOf(-100, 0)) for (released in listOf(false, true)) {
            assertEquals(0f, ButtonHapticProfile.scale(strength, released))
            assertEquals(0, ButtonHapticProfile.peakAmplitude(strength, released))
            assertEquals(0, ButtonHapticProfile.holdDuration(strength, released))
            assertTrue(ButtonHapticProfile.waveform(strength, released).amplitudes.isEmpty())
        }
    }

    @Test fun `entire range is monotonic with a wide amplitude difference`() {
        val peaks = (1..100).map { ButtonHapticProfile.peakAmplitude(it, false) }
        assertTrue(peaks.zipWithNext().all { (a, b) -> b >= a })
        assertTrue(ButtonHapticProfile.peakAmplitude(10, false) < 20)
        assertEquals(255, ButtonHapticProfile.peakAmplitude(100, false))
        assertEquals(255, ButtonHapticProfile.peakAmplitude(999, false))
        assertTrue(ButtonHapticProfile.holdDuration(10, false) < ButtonHapticProfile.holdDuration(100, false))
    }

    @Test fun `release is lighter and waveforms explicitly stop within 15 ms`() {
        for (strength in 10..100) {
            assertTrue(ButtonHapticProfile.peakAmplitude(strength, true) < ButtonHapticProfile.peakAmplitude(strength, false))
            for (released in listOf(false, true)) {
                val pulse = ButtonHapticProfile.waveform(strength, released)
                assertEquals(pulse.timings.size, pulse.amplitudes.size)
                assertTrue(pulse.timings.sum() in 1..15)
                assertEquals(0, pulse.amplitudes.last())
            }
        }
    }

    @Test fun `fast release does not interrupt the press click`() {
        val gate = ButtonHapticGate()
        assertTrue(gate.accept(false, 100))
        assertFalse(gate.accept(true, 120))
        assertTrue(gate.accept(true, 135))
    }

    @Test fun `same frame diagonal changes collapse but subsequent presses work`() {
        val gate = ButtonHapticGate()
        assertTrue(gate.accept(false, 100))
        assertFalse(gate.accept(false, 101))
        assertTrue(gate.accept(false, 112))
        assertFalse(gate.accept(true, 130))
        assertTrue(gate.accept(true, 150))
        assertTrue(gate.accept(false, 160))
    }

    @Test fun `orphan and duplicate releases do not create extra ticks`() {
        val gate = ButtonHapticGate()
        assertFalse(gate.accept(true, 100))
        assertTrue(gate.accept(false, 110))
        assertTrue(gate.accept(true, 200))
        assertFalse(gate.accept(true, 201))
    }
}
