package com.rockscoder.abacuskids.domain

import org.junit.Assert.*
import org.junit.Test

class MentalEngineTest {
    @Test fun allFourStagesMatchPwaConfiguration() {
        assertEquals(4, MentalEngine.stages.size)
        assertEquals(MentalFade.FULL, MentalEngine.stageById(1).fade)
        assertEquals(MentalFade.FAINT, MentalEngine.stageById(2).fade)
        assertEquals(MentalFade.GHOST, MentalEngine.stageById(3).fade)
        assertEquals(MentalFade.HIDDEN, MentalEngine.stageById(4).fade)
        assertEquals(MentalInput.ABACUS, MentalEngine.stageById(2).input)
        assertEquals(MentalInput.PAD, MentalEngine.stageById(3).input)
    }

    @Test fun stageIdsAndDifficultyAreClamped() {
        assertEquals(1, MentalEngine.clampStage(-4))
        assertEquals(4, MentalEngine.clampStage(99))
        assertEquals("Beads", MentalEngine.stageById(0).name)
        assertEquals(3, MentalEngine.difficultyFor(4))
    }

    @Test fun everyThirdQuestionIsVisualization() {
        assertFalse(MentalEngine.isVisualizationTurn(0))
        assertFalse(MentalEngine.isVisualizationTurn(1))
        assertTrue(MentalEngine.isVisualizationTurn(2))
        assertTrue(MentalEngine.isVisualizationTurn(5))
        assertFalse(MentalEngine.isVisualizationTurn(6))
    }

    @Test fun visualizationShowsFullAbacusOnlyDuringLookWindow() {
        val look = MentalEngine.questionPlan(4, 2, looking = true)
        assertEquals(MentalQuestionKind.VISUALIZATION, look.kind)
        assertTrue(look.showAbacus)
        assertEquals(MentalFade.FULL, look.fade)
        assertEquals(MentalEngine.LOOK_MS, look.lookDurationMs)

        val recall = MentalEngine.questionPlan(4, 2, looking = false)
        assertFalse(recall.showAbacus)
        assertEquals(0L, recall.lookDurationMs)
    }

    @Test fun stageFadesAndInputModeArePreservedForSumQuestions() {
        val full = MentalEngine.questionPlan(1, 0, false)
        val faint = MentalEngine.questionPlan(2, 0, false)
        val ghost = MentalEngine.questionPlan(3, 0, false)
        val hidden = MentalEngine.questionPlan(4, 0, false)
        assertTrue(full.showAbacus)
        assertTrue(faint.showAbacus)
        assertTrue(ghost.showAbacus)
        assertFalse(hidden.showAbacus)
        assertEquals(MentalInput.ABACUS, full.input)
        assertEquals(MentalInput.PAD, ghost.input)
    }

    @Test fun fiveCorrectAdvancesAndThreeWrongRegresses() {
        assertEquals(2, MentalEngine.stageStep(1, listOf(true, true, true, true, true)))
        assertEquals(1, MentalEngine.stageStep(2, listOf(false, false, false)))
        assertEquals(3, MentalEngine.stageStep(3, listOf(true, false, true, true, true)))
        assertEquals(4, MentalEngine.stageStep(4, listOf(true, true, true, true, true)))
        assertEquals(1, MentalEngine.stageStep(1, listOf(false, false, false)))
    }

    @Test fun numberPadHandlesLeadingZeroLimitAndInvalidDigits() {
        assertEquals("5", MentalEngine.appendDigit("0", 5, 3))
        assertEquals("12", MentalEngine.appendDigit("1", 2, 3))
        assertEquals("12", MentalEngine.appendDigit("12", 3, 2))
        assertEquals("12", MentalEngine.appendDigit("12", 10, 3))
        assertEquals("1", MentalEngine.backspace("12"))
        assertEquals("", MentalEngine.backspace("1"))
        assertEquals(12, MentalEngine.entryValue("12"))
        assertNull(MentalEngine.entryValue(""))
        assertNull(MentalEngine.entryValue("x"))
    }
}
