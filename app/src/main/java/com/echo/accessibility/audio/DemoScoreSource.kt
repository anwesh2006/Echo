package com.echo.accessibility.audio

/** One simulated sound followed by silence. No microphone or model is used by this source. */
object DemoScoreSource {
    fun windowsFor(category: SoundCategory): List<Map<SoundCategory, Float>> =
        List(3) { mapOf(category to 0.95f) } + List(2) { emptyMap() }
}
