package com.rockscoder.abacuskids.domain

enum class Finger { THUMB, INDEX }
enum class MoveKind { EARTH_UP, EARTH_DOWN, HEAVEN_DOWN, HEAVEN_UP }
enum class HintNote { FRIEND_5, CARRY, BORROW }

data class HintStep(
    val op: String,
    val rod: Int,
    val place: Int,
    val move: MoveKind,
    val count: Int,
    val finger: Finger,
    val note: HintNote? = null,
    val before: Long,
    val after: Long
)

data class HintResult(val start: Long, val answer: Long, val steps: List<HintStep>)

private class UnsupportedHint : RuntimeException()

/** Faithful Kotlin port of the PWA's two-finger Soroban hint generator. */
object HintEngine {
    const val MAX_STEPS = 14
    private data class Context(
        val rods: MutableList<RodState>,
        val steps: MutableList<HintStep> = mutableListOf(),
        var op: String = ""
    ) {
        fun total(): Long = Soroban.beadsToNumber(rods)
    }

    fun buildHint(problem: LessonProblem, rods: Int): HintResult? {
        if (problem.type != ProblemType.ADD && problem.type != ProblemType.SUB) return null
        val first = problem.operands.firstOrNull() ?: return null
        val rest = problem.operands.drop(1)
        if (rest.isEmpty() || first < 0) return null
        return try {
            val context = Context(Soroban.numberToBeads(first.toLong(), rods).toMutableList())
            for (term in rest) {
                if (term < 0) throw UnsupportedHint()
                context.op = (if (problem.type == ProblemType.ADD) "+" else "−") + term
                val digits = term.toString().map { it.digitToInt() }
                digits.forEachIndexed { i, digit ->
                    val index = rods - 1 - (digits.size - 1 - i)
                    if (index < 0) throw UnsupportedHint()
                    if (problem.type == ProblemType.ADD) addDigit(context, index, digit)
                    else subtractDigit(context, index, digit)
                }
            }
            val expected = LessonEngine.expectedAnswer(problem)
            if (!expected.isFinite() || expected < 0 || expected % 1.0 != 0.0 || expected > Soroban.maxValue(rods).toDouble()) {
                throw UnsupportedHint()
            }
            val answer = expected.toLong()
            if (context.total() != answer || context.steps.isEmpty() || context.steps.size > MAX_STEPS) null
            else HintResult(first.toLong(), answer, context.steps.toList())
        } catch (_: UnsupportedHint) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun move(c: Context, index: Int, kind: MoveKind, count: Int, note: HintNote? = null) {
        val before = c.total()
        val current = c.rods[index]
        val next = when (kind) {
            MoveKind.EARTH_UP -> current.copy(earth = current.earth + count)
            MoveKind.EARTH_DOWN -> current.copy(earth = current.earth - count)
            MoveKind.HEAVEN_DOWN -> current.copy(heaven = true)
            MoveKind.HEAVEN_UP -> current.copy(heaven = false)
        }
        if (next.earth !in 0..4 ||
            (kind == MoveKind.HEAVEN_DOWN && current.heaven) ||
            (kind == MoveKind.HEAVEN_UP && !current.heaven)
        ) throw UnsupportedHint()
        c.rods[index] = next
        c.steps += HintStep(
            op = c.op,
            rod = index,
            place = c.rods.size - 1 - index,
            move = kind,
            count = count,
            finger = if (kind == MoveKind.EARTH_UP) Finger.THUMB else Finger.INDEX,
            note = note,
            before = before,
            after = c.total()
        )
    }

    private fun addDigit(c: Context, index: Int, digit: Int, note: HintNote? = null) {
        if (digit == 0) return
        if (index < 0) throw UnsupportedHint()
        val rod = c.rods[index]
        if (rod.digit + digit >= 10) {
            if (index == 0) throw UnsupportedHint()
            addDigit(c, index - 1, 1, HintNote.CARRY)
            subtractDigit(c, index, 10 - digit, HintNote.CARRY)
            return
        }
        if (digit <= 4) {
            if (rod.earth + digit <= 4) move(c, index, MoveKind.EARTH_UP, digit, note)
            else {
                move(c, index, MoveKind.HEAVEN_DOWN, 1, note ?: HintNote.FRIEND_5)
                move(c, index, MoveKind.EARTH_DOWN, 5 - digit, note ?: HintNote.FRIEND_5)
            }
        } else {
            move(c, index, MoveKind.HEAVEN_DOWN, 1, note)
            if (digit > 5) move(c, index, MoveKind.EARTH_UP, digit - 5, note)
        }
    }

    private fun subtractDigit(c: Context, index: Int, digit: Int, note: HintNote? = null) {
        if (digit == 0) return
        if (index < 0) throw UnsupportedHint()
        val rod = c.rods[index]
        if (rod.digit < digit) {
            if (index == 0) throw UnsupportedHint()
            subtractDigit(c, index - 1, 1, HintNote.BORROW)
            addDigit(c, index, 10 - digit, HintNote.BORROW)
            return
        }
        if (digit <= 4) {
            if (rod.earth >= digit) move(c, index, MoveKind.EARTH_DOWN, digit, note)
            else {
                move(c, index, MoveKind.HEAVEN_UP, 1, note ?: HintNote.FRIEND_5)
                move(c, index, MoveKind.EARTH_UP, 5 - digit, note ?: HintNote.FRIEND_5)
            }
        } else {
            move(c, index, MoveKind.HEAVEN_UP, 1, note)
            if (digit > 5) move(c, index, MoveKind.EARTH_DOWN, digit - 5, note)
        }
    }

    fun stepText(step: HintStep, rods: Int): String {
        val places = listOf("ones", "tens", "hundreds", "thousands")
        val where = if (rods > 1) " on the ${places.getOrElse(step.place) { "next" }} rod" else ""
        val bead = if (step.count == 1) "bead" else "beads"
        return when (step.move) {
            MoveKind.EARTH_UP -> "Thumb: pull ${step.count} bottom $bead up to the bar$where"
            MoveKind.EARTH_DOWN -> "Index finger: push ${step.count} bottom $bead down, away from the bar$where"
            MoveKind.HEAVEN_DOWN -> "Index finger: push the top bead down to the bar$where"
            MoveKind.HEAVEN_UP -> "Index finger: lift the top bead up, away from the bar$where"
        }
    }
}
