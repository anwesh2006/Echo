package com.echo.accessibility.ui

import android.content.Context
import android.os.Build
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

    fun play(pattern: VibrationPattern): Boolean {
        if (vibrator?.hasVibrator() != true) return false
        vibrator.vibrate(VibrationEffect.createWaveform(pattern.timings(), -1))
        return true
    }

    fun cancel() {
        vibrator?.cancel()
    }
}
