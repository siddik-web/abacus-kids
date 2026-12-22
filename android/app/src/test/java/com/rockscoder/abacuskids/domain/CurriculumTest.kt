package com.rockscoder.abacuskids.domain

import org.junit.Assert.*
import org.junit.Test

class CurriculumTest {
    @Test fun includesAllSixteenSourceLessons() {
        assertEquals(24, Curriculum.all.size)
        assertEquals(12, Curriculum.forTrack(Track.JUNIOR).size)
        assertEquals(12, Curriculum.forTrack(Track.SENIOR).size)
        assertEquals(24, Curriculum.all.map { it.id }.toSet().size)
    }

    @Test fun lessonsPreserveIdsOrderAndUnlockChain() {
        assertEquals("j-01-numbers-1-to-4", Curriculum.forTrack(Track.JUNIOR).first().id)
        assertEquals("j-12-add-and-take-away", Curriculum.forTrack(Track.JUNIOR).last().id)
        assertEquals("s-01-two-digit-numbers", Curriculum.forTrack(Track.SENIOR).first().id)
        assertEquals("s-12-bigger-division", Curriculum.forTrack(Track.SENIOR).last().id)
        val junior = Curriculum.forTrack(Track.JUNIOR)
        assertEquals(junior[1].id, junior[0].unlocks)
        assertNull(junior.last().unlocks)
        assertEquals(Curriculum.forTrack(Track.SENIOR)[1].id, Curriculum.forTrack(Track.SENIOR)[0].unlocks)
    }

    @Test fun lessonProblemsAndIntroMetadataAreBundled() {
        val first = Curriculum.byId("j-01-numbers-1-to-4")!!
        assertEquals("Let's count beads! Pull up one to four beads.", first.introVoice)
        assertEquals("beads-up", first.introAnimation)
        assertEquals(4, first.problems.size)
        assertEquals(ProblemType.SET, first.problems.first().type)
        assertEquals(listOf(1), first.problems.first().operands)
    }

    @Test fun masteryTimingAndAdvancedOperationsArePreserved() {
        val timed = Curriculum.byId("s-01-two-digit-numbers")!!
        assertEquals(20.0, timed.mastery.maxSecondsEach!!, 0.0)
        assertEquals(8, timed.mastery.correct)
        assertEquals(10, timed.mastery.of)
        val multiplication = Curriculum.byId("s-07-multiplication-intro")!!
        val division = Curriculum.byId("s-08-division-intro")!!
        assertEquals(ProblemType.MUL, multiplication.problems.first().type)
        assertEquals(ProblemType.DIV, division.problems.first().type)
        assertEquals(4.0, LessonEngine.expectedAnswer(multiplication.problems.first()), 0.0)
        assertEquals(2.0, LessonEngine.expectedAnswer(division.problems.first()), 0.0)
    }

    @Test fun allLessonProblemsFitTheirDeclaredSoroban() {
        Curriculum.all.forEach { lesson ->
            lesson.problems.forEach { problem ->
                val answer = LessonEngine.expectedAnswer(problem)
                assertTrue("Invalid answer in ${lesson.id}: $answer", answer.isFinite())
                assertTrue("Answer exceeds rods in ${lesson.id}: $answer", answer >= 0 && answer <= Soroban.maxValue(lesson.rods))
            }
        }
    }
}
