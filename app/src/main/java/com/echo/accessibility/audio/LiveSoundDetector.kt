package com.echo.accessibility.audio

/** Turns the model's overlapping label scores into a single most likely category per window. */
internal class LiveSoundDetector {
    private val thresholds = mapOf(
        SoundCategory.DOORBELL to 0.14f,
        SoundCategory.HORN to 0.14f,
        SoundCategory.ALARM to 0.075f,
    )
    private val events = SoundEventDetector(
        thresholds = thresholds,
        releaseWindows = 7,
        immediateThresholds = mapOf(SoundCategory.HORN to 0.30f),
    )

    fun accept(scores: Map<SoundCategory, Float>, enabled: Set<SoundCategory>): List<SoundCategory> {
        val candidate = scores.entries
            .filter { (category, score) ->
                category in enabled && score.isFinite() && score >= thresholds.getValue(category)
            }
            .maxByOrNull { it.value }
        val bestScore = if (candidate == null) emptyMap() else mapOf(candidate.toPair())
        return events.accept(bestScore, enabled)
    }
}
