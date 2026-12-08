package me.magnum.melonds.ui.emulator.model

import org.junit.Assert.*
import org.junit.Test

class PerformanceSnapshotTest {
    @Test fun `a requested 3x target and actual 80fps stay distinct with correct timing units`() {
        val sample = PerformanceSnapshot.fromNative(longArrayOf(1, 12, 1, 180, 80000, 12000, 200, 0, 300))!!
        assertTrue(sample.engineFastForward)
        assertEquals(180, sample.targetFps)
        assertEquals(80.0, sample.fps, 0.0001)
        assertEquals(4.0 / 3.0, sample.actualSpeedMultiplier, 0.0001)
        assertEquals(12.0, sample.processingMs, 0.0001)
        assertEquals(0.2, sample.hintMs, 0.0001)
        assertEquals(0.0, sample.limiterWaitMs, 0.0001)
        assertEquals(0.3, sample.otherMs, 0.0001)
    }

    @Test fun `native default speed remains distinguishable from a UI toggle requesting fast forward`() {
        val sample = PerformanceSnapshot.fromNative(longArrayOf(1, 5, 1, 60, 60000, 6000, 100, 10400, 100))!!
        assertFalse(sample.engineFastForward)
        assertTrue(sample.limiterWaitMs > 10)
        assertEquals(1.0, sample.actualSpeedMultiplier, 0.0001)
    }

    @Test fun `unlimited mode does not treat the unused negative target as a speed limit`() {
        val sample = PerformanceSnapshot.fromNative(longArrayOf(1, 2, 0, -60, 240000, 4000, 20, 0, 140))!!
        assertFalse(sample.limited)
        assertTrue(sample.engineFastForward)
        assertEquals(4.0, sample.actualSpeedMultiplier, 0.0001)
    }

    @Test fun `startup incomplete unsupported and invalid native samples are rejected`() {
        assertNull(PerformanceSnapshot.fromNative(LongArray(9)))
        assertNull(PerformanceSnapshot.fromNative(LongArray(8)))
        val valid = longArrayOf(1, 1, 1, 180, 80000, 12000, 200, 0, 300)
        for ((index, badValue) in listOf(0 to 2L, 1 to 0L, 2 to 3L, 3 to 0L, 4 to -1L, 5 to -1L, 8 to -1L)) {
            assertNull(PerformanceSnapshot.fromNative(valid.copyOf().apply { this[index] = badValue }))
        }
    }
}
