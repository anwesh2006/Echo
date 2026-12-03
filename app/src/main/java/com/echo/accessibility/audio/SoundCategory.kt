package com.echo.accessibility.audio

enum class SoundCategory(val key: String, val title: String, val defaultPattern: VibrationPattern) {
    DOORBELL("doorbell", "Doorbell", VibrationPattern(pulses = 2, pulseMs = 120)),
    HORN("horn", "Vehicle horn", VibrationPattern(pulses = 1, pulseMs = 450)),
    ALARM("alarm", "Alarm", VibrationPattern(pulses = 3, pulseMs = 120));

    val alertTitle: String get() = "$title detected"

    companion object {
        fun fromKey(key: String): SoundCategory? = entries.firstOrNull { it.key == key }
    }
}

data class VibrationPattern(val pulses: Int, val pulseMs: Int) {
    init {
        require(pulses in PULSE_COUNTS)
        require(pulseMs in PULSE_LENGTHS)
    }

    fun timings(): LongArray = LongArray(pulses * 2) { index ->
        when {
            index == 0 -> 0L
            index % 2 == 0 -> 100L
            else -> pulseMs.toLong()
        }
    }

    companion object {
        val PULSE_COUNTS = 1..5
        val PULSE_LENGTHS = 60..600
    }
}
