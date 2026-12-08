package me.magnum.melonds.ui.emulator.model

/** Versioned native timing sample; processing includes emulation and renderer/driver work. */
data class PerformanceSnapshot(
    val sequence: Long,
    val limited: Boolean,
    val targetFps: Int,
    val fps: Double,
    val processingMs: Double,
    val hintMs: Double,
    val limiterWaitMs: Double,
    val otherMs: Double,
) {
    val engineFastForward: Boolean get() = !limited || targetFps != 60
    val actualSpeedMultiplier: Double get() = fps / 60.0

    companion object {
        fun fromNative(values: LongArray): PerformanceSnapshot? {
            if (values.size != 9 || values[0] != 1L || values[1] <= 0) return null
            if (values[2] !in 0L..1L || values[3] !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) return null
            if (values[2] == 1L && values[3] <= 0) return null
            if (values.drop(4).any { it < 0 }) return null
            return PerformanceSnapshot(values[1], values[2] == 1L, values[3].toInt(),
                values[4] / 1000.0, values[5] / 1000.0, values[6] / 1000.0,
                values[7] / 1000.0, values[8] / 1000.0)
        }
    }
}
