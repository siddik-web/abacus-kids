package com.rockscoder.abacuskids.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LessonEngineTest {
    private val lesson = LessonDefinition(
        id = "junior-01",
        track = Track.JUNIOR,
        title = "First numbers",
        rods = 1,
        problems = listOf(
            LessonProblem(ProblemType.SET, listOf(4)),
            LessonProblem(ProblemType.ADD, listOf(3, 2))
        ),
        mastery = LessonMastery(correct = 2, of = 3, maxSecondsEach = 8.0),
        unlocks = "junior-02"
    )

    @Test
    fun calculatesEveryProblemTypeAndStartValue() {
        assertEquals(7.0, LessonEngine.expectedAnswer(LessonProblem(ProblemType.ADD, listOf(3, 4))), 0.0)
        assertEquals(5.0, LessonEngine.expectedAnswer(LessonProblem(ProblemType.SUB, listOf(9, 2, 2))), 0.0)
        assertEquals(12.0, LessonEngine.expectedAnswer(LessonProblem(ProblemType.MUL, listOf(3, 4))), 0.0)
        assertEquals(3.0, LessonEngine.expectedAnswer(LessonProblem(ProblemType.DIV, listOf(12, 4))), 0.0)
        assertTrue(LessonEngine.expectedAnswer(LessonProblem(ProblemType.DIV, listOf(12, 0))).isNaN())
        assertEquals(9, LessonEngine.startValue(LessonProblem(ProblemType.SUB, listOf(9, 3))))
        assertEquals(0, LessonEngine.startValue(LessonProblem(ProblemType.MUL, listOf(3, 4))))
    }

    @Test
    fun formatsPromptsAndChecksAnswers() {
        assertEquals("Show 8", LessonEngine.problemText(LessonProblem(ProblemType.SET, listOf(8))))
        assertEquals("8 + 2 + 1", LessonEngine.problemText(LessonProblem(ProblemType.ADD, listOf(8, 2, 1))))
        assertEquals("9 - 3", LessonEngine.problemText(LessonProblem(ProblemType.SUB, listOf(9, 3))))
        assertEquals("3 × 4", LessonEngine.problemText(LessonProblem(ProblemType.MUL, listOf(3, 4))))
        assertEquals("12 ÷ 4", LessonEngine.problemText(LessonProblem(ProblemType.DIV, listOf(12, 4))))
        assertTrue(LessonEngine.isCorrect(LessonProblem(ProblemType.ADD, listOf(4, 5)), 9))
        assertFalse(LessonEngine.isCorrect(LessonProblem(ProblemType.ADD, listOf(4, 5)), 8))
    }

    @Test
    fun masteryHonorsTimeLimitButCorrectAnswersStillCountInAccuracy() {
        val attempts = listOf(
            LessonAttempt(true, 4.0),
            LessonAttempt(true, 10.0),
            LessonAttempt(false, 2.0)
        )
        val result = LessonEngine.evaluateSession(lesson, attempts)
        assertFalse(result.mastered)
        assertEquals(1, result.masteredCount)
        assertEquals(2, result.correctCount)
        assertEquals(3, result.total)
        assertEquals(1, result.stars)
    }

    @Test
    fun masteredSessionAwardsTwoOrThreeStarsByAccuracy() {
        val three = LessonEngine.evaluateSession(
            lesson,
            listOf(LessonAttempt(true, 1.0), LessonAttempt(true, 2.0), LessonAttempt(true, 3.0))
        )
        assertTrue(three.mastered)
        assertEquals(3, three.stars)
        val two = LessonEngine.evaluateSession(
            lesson,
            listOf(LessonAttempt(true, 1.0), LessonAttempt(true, 2.0), LessonAttempt(false, 3.0))
        )
        assertEquals(2, two.stars)
    }

    @Test
    fun sessionUsesRequestedQuestionCountAndSeededRandomness() {
        val first = LessonEngine.sessionProblems(lesson, Random(42))
        val second = LessonEngine.sessionProblems(lesson, Random(42))
        assertEquals(3, first.size)
        assertEquals(first, second)
        assertTrue(first.zipWithNext().all { (a, b) -> a != b })
    }

    @Test
    fun unlocksFirstLessonAndLessonsFollowingCompletedPrerequisites() {
        val next = lesson.copy(id = "junior-02", unlocks = "junior-03")
        assertEquals(setOf("junior-01"), LessonEngine.unlockedIds(listOf(lesson, next), emptySet()))
        assertEquals(setOf("junior-01", "junior-02"), LessonEngine.unlockedIds(listOf(lesson, next), setOf("junior-01")))
    }
}
