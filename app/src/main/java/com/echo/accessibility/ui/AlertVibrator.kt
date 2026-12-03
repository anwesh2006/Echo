package com.echo.accessibility.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.echo.accessibility.audio.VibrationPattern

class AlertVibrator(context: Context) {
    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    @Suppress("DEPRECATION")
    fun play(pattern: VibrationPattern, backgroundAlert: Boolean = false): Boolean {
        if (vibrator?.hasVibrator() != true) return false
        val effect = VibrationEffect.createWaveform(pattern.timings(), -1)
        if (!backgroundAlert) {
            vibrator.vibrate(effect)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
        } else {
            val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
            vibrator.vibrate(effect, attributes)
        }
        return true
    }

    fun cancel() {
        vibrator?.cancel()
    }
}
