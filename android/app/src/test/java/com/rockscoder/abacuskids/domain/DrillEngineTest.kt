package com.rockscoder.abacuskids.domain

import org.junit.Assert.*
import org.junit.Test

class DrillEngineTest {
    @Test fun levelSpecsMatchBothTracks() {
        assertEquals(LevelSpec(1, 9, 2), DrillEngine.levelSpec(Track.JUNIOR, 1))
        assertEquals(LevelSpec(2, 99, 2), DrillEngine.levelSpec(Track.JUNIOR, 5))
        assertEquals(LevelSpec(3, 999, 3), DrillEngine.levelSpec(Track.SENIOR, 5))
        assertEquals(LevelSpec(1, 9, 2), DrillEngine.levelSpec(Track.JUNIOR, 0))
    }

    @Test fun seededGeneratorIsReproducibleAndWithinCapacity() {
        val first = DrillEngine.makeItem(DrillKind.LISTENING, Track.SENIOR, 5, SeededRandom(42))
        val second = DrillEngine.makeItem(DrillKind.LISTENING, Track.SENIOR, 5, SeededRandom(42))
        assertEquals(first, second)
        assertEquals(5, first.terms.size)
        assertTrue(first.terms.sum() in 0..999)
        assertTrue(first.terms.all { kotlin.math.abs(it) <= 999 })
    }

    @Test fun flashRhythmAndListeningUseCorrectShapes() {
        assertEquals(1, DrillEngine.makeItem(DrillKind.FLASH, Track.JUNIOR, 1, SeededRandom(1)).terms.size)
        assertEquals(2, DrillEngine.makeItem(DrillKind.RHYTHM, Track.JUNIOR, 1, SeededRandom(1)).terms.size)
        assertEquals(3, DrillEngine.makeItem(DrillKind.LISTENING, Track.JUNIOR, 1, SeededRandom(1)).terms.size)
    }

    @Test fun promptsAnswersAndRhythmStartValueMatchPwa() {
        val item = DrillItem(listOf(5, 3, -2))
        assertEquals(6, DrillEngine.answer(item))
        assertEquals("5 + 3 - 2", DrillEngine.text(item))
        assertEquals("minus 2", DrillEngine.termSpeech(item, 2))
        assertEquals(5, DrillEngine.startValue(DrillKind.RHYTHM, item))
        assertEquals(0, DrillEngine.startValue(DrillKind.FLASH, item))
    }

    @Test fun rhythmTimingMatchesFivePresets() {
        assertEquals(RhythmTiming(50, 8, 1200, 9.6), DrillEngine.rhythmTiming(1))
        assertEquals(RhythmTiming(90, 5, 667, 5.0 / 1.5), DrillEngine.rhythmTiming(5))
    }

    @Test fun adaptiveLevelUsesConsecutiveAnswers() {
        assertEquals(2, DrillEngine.nextLevel(1, listOf(true, true, true, true)))
        assertEquals(1, DrillEngine.nextLevel(2, listOf(false, false, false)))
        assertEquals(3, DrillEngine.nextLevel(3, listOf(true, false, true, true)))
        assertEquals(5, DrillEngine.nextLevel(5, listOf(true, true, true, true)))
        assertEquals(1, DrillEngine.nextLevel(1, listOf(false, false, false)))
    }

    @Test fun starsUsePwaThresholds() {
        assertEquals(3, DrillEngine.starsFor(9, 10))
        assertEquals(2, DrillEngine.starsFor(7, 10))
        assertEquals(1, DrillEngine.starsFor(4, 10))
        assertEquals(0, DrillEngine.starsFor(3, 10))
        assertEquals(0, DrillEngine.starsFor(2, 2))
    }
}
