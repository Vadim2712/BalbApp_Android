package ru.nickzhirnoff2.bulbapp.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Impact strengths mirroring the UIKit feedback generators. */
enum class ImpactStrength { LIGHT, MEDIUM, HEAVY }

/**
 * Thin wrapper over the platform vibrator reproducing the haptic cues of the
 * design: short impacts with configurable intensity and success/warning
 * notification patterns.
 */
class Haptics(context: Context) {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun impact(strength: ImpactStrength, intensity: Float = 1f) {
        if (!vibrator.hasVibrator()) return
        val amplitude = (intensity.coerceIn(0f, 1f) * 255).toInt().coerceIn(1, 255)
        val duration = when (strength) {
            ImpactStrength.LIGHT -> 8L
            ImpactStrength.MEDIUM -> 14L
            ImpactStrength.HEAVY -> 20L
        }
        vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
    }

    fun success() {
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 35, 60, 35), intArrayOf(0, 180, 0, 255), -1)
        )
    }

    fun warning() {
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 30, 70, 30, 70, 30), intArrayOf(0, 160, 0, 160, 0, 160), -1)
        )
    }
}
