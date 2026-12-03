package com.echo.accessibility.audio

/** Receives normalized category scores in chronological order, one call per model window. */
class SoundEventDetector(
    private val thresholds: Map<SoundCategory, Float>,
    private val confirmationWindows: Int = 2,
    private val releaseWindows: Int = 2,
    private val immediateThresholds: Map<SoundCategory, Float> = emptyMap(),
) {
    init {
        require(SoundCategory.entries.all { thresholds[it]?.let { score -> score in 0f..1f } == true })
        require(confirmationWindows > 0)
        require(releaseWindows > 0)
        require(immediateThresholds.all { (category, score) -> score in thresholds.getValue(category)..1f })
    }

    private data class CategoryState(
        var positiveWindows: Int = 0,
        var quietWindows: Int = 0,
        var active: Boolean = false,
    )

    private val states = SoundCategory.entries.associateWith { CategoryState() }

    fun accept(scores: Map<SoundCategory, Float>, enabled: Set<SoundCategory>): List<SoundCategory> =
        SoundCategory.entries.filter { category ->
            val state = states.getValue(category)
            if (category !in enabled) {
                reset(state)
                return@filter false
            }

            val score = scores[category]
            if (score == null || score < thresholds.getValue(category) || !score.isFinite()) {
                state.positiveWindows = 0
                if (state.active && ++state.quietWindows >= releaseWindows) reset(state)
                return@filter false
            }

            state.quietWindows = 0
            if (state.active) return@filter false
            state.positiveWindows++
            val immediateThreshold = immediateThresholds[category] ?: Float.POSITIVE_INFINITY
            if (score < immediateThreshold && state.positiveWindows < confirmationWindows) return@filter false

            state.active = true
            true
        }

    fun reset() = states.values.forEach(::reset)

    private fun reset(state: CategoryState) {
        state.positiveWindows = 0
        state.quietWindows = 0
        state.active = false
    }
}
