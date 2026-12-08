package me.magnum.melonds.common.vibration

interface VibratorDelegate {
    fun supportsVibration(): Boolean
    fun supportsVibrationAmplitude(): Boolean
    fun vibrate(duration: Int, amplitude: Int)
    fun vibrateButton(strength: Int, released: Boolean) {
        val amplitude = ButtonHapticProfile.peakAmplitude(strength, released)
        if (amplitude == 0) return
        vibrate(ButtonHapticProfile.holdDuration(strength, released) + 3, amplitude)
    }
    fun startVibrating()
    fun stopVibrating()
}
