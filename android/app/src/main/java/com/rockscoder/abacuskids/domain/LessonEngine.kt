package com.rockscoder.abacuskids.domain

import kotlin.random.Random

enum class ProblemType { SET, ADD, SUB, MUL, DIV }
enum class Track { JUNIOR, SENIOR }

data class LessonProblem(
    val type: ProblemType,
    val operands: List<Int>,
    val hint: String? = null
) {
    init {
        require(operands.isNotEmpty()) { "a problem must have at least one operand" }
        if (type in setOf(ProblemType.MUL, ProblemType.DIV)) {
            require(operands.size >= 2) { "$type requires two operands" }
        }
    }
}

data class LessonMastery(val correct: Int, val of: Int, val maxSecondsEach: Double? = null) {
    init {
        require(correct >= 0 && of >= 0 && correct <= of)
        require(maxSecondsEach == null || maxSecondsEach >= 0.0)
    }
}

data class LessonDefinition(
    val id: String,
    val track: Track,
    val title: String,
    val rods: Int,
    val problems: List<LessonProblem>,
    val mastery: LessonMastery,
    val unlocks: String? = null,
    val introVoice: String = "",
    val introAnimation: String? = null
) {
    init {
        require(id.isNotBlank())
        require(rods in 1..Soroban.MAX_RODS)
    }
}

data class LessonAttempt(val correct: Boolean, val seconds: Double) {
    init { require(seconds >= 0.0) }
}

data class LessonSessionResult(
    val mastered: Boolean,
    val masteredCount: Int,
    val correctCount: Int,
    val total: Int,
    val stars: Int
)

object LessonEngine {
    fun expectedAnswer(problem: LessonProblem): Double {
        val first = problem.operands.first().toDouble()
        return when (problem.type) {
            ProblemType.SET -> first
            ProblemType.ADD -> problem.operands.sum().toDouble()
            ProblemType.SUB -> problem.operands.drop(1).fold(first) { value, term -> value - term }
            ProblemType.MUL -> first * problem.operands[1]
            ProblemType.DIV -> if (problem.operands[1] == 0) Double.NaN else first / problem.operands[1]
        }
    }

    fun startValue(problem: LessonProblem): Int =
        if (problem.type == ProblemType.ADD || problem.type == ProblemType.SUB) problem.operands.first() else 0

    fun problemText(problem: LessonProblem): String {
        val first = problem.operands.first()
        val rest = problem.operands.drop(1)
        return when (problem.type) {
            ProblemType.SET -> "Show $first"
            ProblemType.ADD -> problem.operands.joinToString(" + ")
            ProblemType.SUB -> problem.operands.joinToString(" - ")
            ProblemType.MUL -> "$first × ${rest.first()}"
            ProblemType.DIV -> "$first ÷ ${rest.first()}"
        }
    }

    fun isCorrect(problem: LessonProblem, value: Long): Boolean =
        expectedAnswer(problem) == value.toDouble()

    fun countsForMastery(lesson: LessonDefinition, attempt: LessonAttempt): Boolean =
        attempt.correct && (lesson.mastery.maxSecondsEach == null || attempt.seconds <= lesson.mastery.maxSecondsEach)

    fun evaluateSession(lesson: LessonDefinition, attempts: List<LessonAttempt>): LessonSessionResult {
        val window = attempts.take(lesson.mastery.of)
        val masteredCount = window.count { countsForMastery(lesson, it) }
        val correctCount = window.count { it.correct }
        val mastered = masteredCount >= lesson.mastery.correct
        val ratio = if (window.isEmpty()) 0.0 else correctCount.toDouble() / window.size
        val stars = if (mastered) {
            if (ratio >= 0.95) 3 else 2
        } else if (ratio >= 0.5) 1 else 0
        return LessonSessionResult(mastered, masteredCount, correctCount, window.size, stars)
    }

    /** Repeats shuffled pools as needed and avoids a repeated boundary item when possible. */
    fun sessionProblems(lesson: LessonDefinition, random: Random = Random.Default): List<LessonProblem> {
        if (lesson.problems.isEmpty() || lesson.mastery.of == 0) return emptyList()
        val output = mutableListOf<LessonProblem>()
        while (output.size < lesson.mastery.of) {
            val bag = lesson.problems.shuffled(random).toMutableList()
            if (bag.size > 1 && bag.first() == output.lastOrNull()) {
                bag.add(bag.removeAt(0))
            }
            output.addAll(bag)
        }
        return output.take(lesson.mastery.of)
    }

    fun unlockedIds(lessons: List<LessonDefinition>, completed: Set<String>): Set<String> {
        val open = linkedSetOf<String>()
        lessons.firstOrNull()?.let { open.add(it.id) }
        lessons.filter { it.id in completed }.mapNotNullTo(open) { it.unlocks }
        return open
    }

    fun orderLessons(lessons: List<LessonDefinition>, track: Track): List<LessonDefinition> =
        lessons.filter { it.track == track }.sortedBy { it.id }
}
