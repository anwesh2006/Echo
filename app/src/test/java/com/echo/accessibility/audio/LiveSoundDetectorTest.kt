package com.echo.accessibility.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveSoundDetectorTest {
    private val detector = LiveSoundDetector()
    private val enabled = SoundCategory.entries.toSet()

    @Test
    fun highConfidenceShortHornCanAlertInOneWindow() {
        val horn = mapOf(SoundCategory.HORN to 0.50f)
        assertEquals(listOf(SoundCategory.HORN), detector.accept(horn, enabled))
        assertTrue(detector.accept(horn, enabled).isEmpty())
    }

    @Test
    fun oneDoorbellDoesNotAlsoTriggerAnAlarmFromTheSameScores() {
        val scores = mapOf(SoundCategory.DOORBELL to 0.95f, SoundCategory.ALARM to 0.26f)
        detector.accept(scores, enabled)
        assertEquals(listOf(SoundCategory.DOORBELL), detector.accept(scores, enabled))
        assertTrue(detector.accept(scores, enabled).isEmpty())
    }

    @Test
    fun briefGapsInAlarmRepeatDoNotAlertAgain() {
        val alarm = mapOf(SoundCategory.ALARM to 0.15f)
        detector.accept(alarm, enabled)
        assertEquals(listOf(SoundCategory.ALARM), detector.accept(alarm, enabled))
        repeat(6) { detector.accept(emptyMap(), enabled) }
        assertTrue(detector.accept(alarm, enabled).isEmpty())
        repeat(7) { detector.accept(emptyMap(), enabled) }
        assertTrue(detector.accept(alarm, enabled).isEmpty())
        assertEquals(listOf(SoundCategory.ALARM), detector.accept(alarm, enabled))
    }
}
