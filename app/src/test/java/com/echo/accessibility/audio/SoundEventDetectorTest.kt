package com.echo.accessibility.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SoundEventDetectorTest {
    private val all = SoundCategory.entries.toSet()
    private val detector = SoundEventDetector(all.associateWith { 0.7f })
    private val doorbell = SoundCategory.DOORBELL
    private val doorbellWindow = mapOf(doorbell to 0.95f)

    @Test
    fun confirmsOnceUntilTheSoundClears() {
        assertEquals(emptyList<SoundCategory>(), detector.accept(doorbellWindow, all))
        assertEquals(listOf(doorbell), detector.accept(doorbellWindow, all))
        detector.accept(emptyMap(), all)
        assertEquals(emptyList<SoundCategory>(), detector.accept(doorbellWindow, all))
        detector.accept(emptyMap(), all)
        detector.accept(emptyMap(), all)
        assertEquals(emptyList<SoundCategory>(), detector.accept(doorbellWindow, all))
        assertEquals(listOf(doorbell), detector.accept(doorbellWindow, all))
    }

    @Test
    fun disabledCategoriesDiscardPendingConfirmation() {
        detector.accept(doorbellWindow, all)
        assertEquals(emptyList<SoundCategory>(), detector.accept(doorbellWindow, all - doorbell))
        assertEquals(emptyList<SoundCategory>(), detector.accept(doorbellWindow, all))
    }

    @Test
    fun demoProducesOneEventForEachEnabledSound() {
        for (category in SoundCategory.entries) {
            val detections = DemoScoreSource.windowsFor(category).flatMap { detector.accept(it, all) }
            assertEquals(listOf(category), detections)
        }
    }

    @Test
    fun vibrationWaveformStartsImmediatelyAndSeparatesPulses() {
        assertArrayEquals(longArrayOf(0, 120, 100, 120), doorbell.defaultPattern.timings())
    }
}
