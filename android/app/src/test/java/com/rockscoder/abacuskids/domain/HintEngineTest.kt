package com.rockscoder.abacuskids.domain

import org.junit.Assert.*
import org.junit.Test

class HintEngineTest {
    @Test fun directAdditionUsesThumb() {
        val hint = HintEngine.buildHint(LessonProblem(ProblemType.ADD, listOf(2, 2)), 1)!!
        assertEquals(4L, hint.answer)
        assertEquals(MoveKind.EARTH_UP, hint.steps.single().move)
        assertEquals(Finger.THUMB, hint.steps.single().finger)
        assertEquals(2L, hint.steps.single().before)
        assertEquals(4L, hint.steps.single().after)
    }

    @Test fun friendOfFiveUsesHeavenAndEarthMoves() {
        val hint = HintEngine.buildHint(LessonProblem(ProblemType.ADD, listOf(2, 4)), 1)!!
        assertEquals(6L, hint.answer)
        assertEquals(listOf(MoveKind.HEAVEN_DOWN, MoveKind.EARTH_DOWN), hint.steps.map { it.move })
        assertTrue(hint.steps.all { it.note == HintNote.FRIEND_5 })
    }

    @Test fun carryAcrossRodsIsExplained() {
        val hint = HintEngine.buildHint(LessonProblem(ProblemType.ADD, listOf(8, 5)), 2)!!
        assertEquals(13L, hint.answer)
        assertTrue(hint.steps.any { it.note == HintNote.CARRY })
        assertEquals(13L, hint.steps.last().after)
    }

    @Test fun borrowAcrossRodsIsExplained() {
        val hint = HintEngine.buildHint(LessonProblem(ProblemType.SUB, listOf(12, 5)), 2)!!
        assertEquals(7L, hint.answer)
        assertTrue(hint.steps.any { it.note == HintNote.BORROW })
        assertEquals(7L, hint.steps.last().after)
    }

    @Test fun unsupportedOperationsAndImpossibleHintsReturnNull() {
        assertNull(HintEngine.buildHint(LessonProblem(ProblemType.SET, listOf(4)), 1))
        assertNull(HintEngine.buildHint(LessonProblem(ProblemType.SUB, listOf(3, 5)), 1))
    }

    @Test fun stepTextIsChildFriendlyAndNamesPlace() {
        val hint = HintEngine.buildHint(LessonProblem(ProblemType.ADD, listOf(2, 2)), 2)!!
        assertEquals("Thumb: pull 2 bottom beads up to the bar on the ones rod", HintEngine.stepText(hint.steps.single(), 2))
    }
}
