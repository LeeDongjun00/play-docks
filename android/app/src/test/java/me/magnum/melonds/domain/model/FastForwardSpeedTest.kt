package me.magnum.melonds.domain.model

import org.junit.Assert.*
import org.junit.Test

class FastForwardSpeedTest {
    @Test fun `decimal input preserves exact tenths including fractional speeds`() {
        assertEquals("2.5", FastForwardSpeed.parse("2.5"))
        assertEquals("1.7", FastForwardSpeed.parse(" 1,7 "))
        assertEquals("0.1", FastForwardSpeed.parse("0.1"))
        assertEquals("100.0", FastForwardSpeed.parse("100"))
        assertEquals("3.0", FastForwardSpeed.parse("3.00"))
    }

    @Test fun `invalid or excessive precision input is rejected without silent rounding`() {
        listOf("", "NaN", "Infinity", "0", "-2", "100.1", "1.25", "1e2", "2..5").forEach {
            assertNull(it, FastForwardSpeed.parse(it))
        }
    }

    @Test fun `existing saved choices and unlimited mode migrate unchanged`() {
        listOf("1.5", "2", "3", "4", "8").forEach {
            assertEquals(it.toFloat(), FastForwardSpeed.stored(it), 0f)
        }
        assertEquals(-1f, FastForwardSpeed.stored("-1"), 0f)
        assertEquals(-1f, FastForwardSpeed.stored("broken"), 0f)
        assertEquals(-1f, FastForwardSpeed.stored(null), 0f)
    }

    @Test fun `fixed speed selection switches immediately and repeated press returns to normal`() {
        val state = FastForwardState()
        assertFalse(state.enabled)
        state.press(Input.FAST_FORWARD_2X)
        assertEquals(2f, state.multiplierOverride, 0f)
        state.press(Input.FAST_FORWARD_5X)
        assertTrue(state.enabled)
        assertEquals(5f, state.multiplierOverride, 0f)
        state.press(Input.FAST_FORWARD_5X)
        assertFalse(state.enabled)
        assertNull(state.selectedInput)
    }

    @Test fun `default button restores configured multiplier rather than retaining last preset`() {
        val state = FastForwardState()
        state.press(Input.FAST_FORWARD)
        assertTrue(state.enabled)
        assertEquals(0f, state.multiplierOverride, 0f)
        state.press(Input.FAST_FORWARD_3X)
        assertEquals(3f, state.multiplierOverride, 0f)
        state.press(Input.FAST_FORWARD)
        assertEquals(Input.FAST_FORWARD, state.selectedInput)
        assertEquals(0f, state.multiplierOverride, 0f)
        state.press(Input.FAST_FORWARD)
        assertFalse(state.enabled)
    }

    @Test fun `each preset maps to its own input and multiplier`() {
        val state = FastForwardState()
        listOf(Input.FAST_FORWARD_2X, Input.FAST_FORWARD_3X, Input.FAST_FORWARD_4X, Input.FAST_FORWARD_5X).forEachIndexed { index, input ->
            state.press(input)
            assertEquals(input, state.selectedInput)
            assertEquals((index + 2).toFloat(), state.multiplierOverride, 0f)
        }
    }
}
