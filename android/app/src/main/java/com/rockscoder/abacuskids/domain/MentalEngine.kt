package com.rockscoder.abacuskids.domain

enum class MentalFade { FULL, FAINT, GHOST, HIDDEN }
enum class MentalInput { ABACUS, PAD }

data class MentalStage(
    val id: Int,
    val name: String,
    val fade: MentalFade,
    val input: MentalInput,
    val voice: String
)

enum class MentalQuestionKind { SUM, VISUALIZATION }

data class MentalQuestionPlan(
    val kind: MentalQuestionKind,
    val showAbacus: Boolean,
    val fade: MentalFade,
    val input: MentalInput,
    val lookDurationMs: Long
)

object MentalEngine {
    const val MAX_STAGE = 4
    const val LOOK_MS = 3_000L
    const val FEEDBACK_MS = 1_100L
    const val DEFAULT_DURATION_SECONDS = 180

    val stages = listOf(
        MentalStage(1, "Beads", MentalFade.FULL, MentalInput.ABACUS, "Use the beads to find the answer."),
        MentalStage(2, "Faint beads", MentalFade.FAINT, MentalInput.ABACUS, "The beads are fading. Try to picture them!"),
        MentalStage(3, "Ghost beads", MentalFade.GHOST, MentalInput.PAD, "The beads are gone. See them in your mind and type the answer."),
        MentalStage(4, "In your head", MentalFade.HIDDEN, MentalInput.PAD, "Do it all in your head. You can do it!")
    )

    fun clampStage(stage: Int): Int = stage.coerceIn(1, MAX_STAGE)
    fun stageById(id: Int): MentalStage = stages[clampStage(id) - 1]
    fun difficultyFor(stage: Int): Int = minOf(3, clampStage(stage))
    fun isVisualizationTurn(questionIndex: Int): Boolean = questionIndex % 3 == 2

    fun questionPlan(stage: Int, questionIndex: Int, looking: Boolean): MentalQuestionPlan {
        val config = stageById(stage)
        val kind = if (isVisualizationTurn(questionIndex)) MentalQuestionKind.VISUALIZATION else MentalQuestionKind.SUM
        return if (kind == MentalQuestionKind.VISUALIZATION) {
            MentalQuestionPlan(
                kind = kind,
                showAbacus = looking,
                fade = MentalFade.FULL,
                input = MentalInput.PAD,
                lookDurationMs = if (looking) LOOK_MS else 0L
            )
        } else {
            MentalQuestionPlan(
                kind = kind,
                showAbacus = config.fade != MentalFade.HIDDEN,
                fade = config.fade,
                input = config.input,
                lookDurationMs = 0L
            )
        }
    }

    /** Move up after five consecutive correct answers, down after three consecutive wrong answers. */
    fun stageStep(stage: Int, recent: List<Boolean>, upAfter: Int = 5, downAfter: Int = 3): Int {
        require(upAfter > 0 && downAfter > 0)
        val current = clampStage(stage)
        val up = recent.takeLast(upAfter)
        if (up.size == upAfter && up.all { it }) return minOf(MAX_STAGE, current + 1)
        val down = recent.takeLast(downAfter)
        if (down.size == downAfter && down.none { it }) return maxOf(1, current - 1)
        return current
    }

    fun appendDigit(entry: String, digit: Int, maxDigits: Int): String {
        if (digit !in 0..9 || maxDigits < 0) return entry
        if (entry == "0") return if (maxDigits >= 1) digit.toString() else entry
        if (entry.length >= maxDigits) return entry
        return entry + digit
    }

    fun backspace(entry: String): String = entry.dropLast(1)
    fun entryValue(entry: String): Int? = if (entry.isEmpty()) null else entry.toIntOrNull()
}
