package com.rockscoder.abacuskids.domain

/** Pure Soroban bead state. A heaven bead is worth five; each earth bead is worth one. */
data class RodState(val heaven: Boolean = false, val earth: Int = 0) {
    init {
        require(earth in 0..4) { "earth must be between 0 and 4" }
    }

    val digit: Int get() = (if (heaven) 5 else 0) + earth
}

object Soroban {
    const val MAX_RODS = 13

    fun maxValue(rods: Int): Long {
        require(rods in 1..MAX_RODS) { "rods must be from 1 to $MAX_RODS" }
        return powerOfTen(rods) - 1L
    }

    fun emptyBeads(rods: Int): List<RodState> {
        require(rods in 1..MAX_RODS) { "rods must be from 1 to $MAX_RODS" }
        return List(rods) { RodState() }
    }

    fun numberToBeads(value: Long, rods: Int): List<RodState> {
        val maximum = maxValue(rods)
        require(value in 0..maximum) { "value must be from 0 to $maximum" }
        return value.toString().padStart(rods, '0').map { char ->
            val digit = char.digitToInt()
            RodState(heaven = digit >= 5, earth = digit % 5)
        }
    }

    fun beadsToNumber(state: List<RodState>): Long {
        require(state.isNotEmpty() && state.size <= MAX_RODS) { "state must contain 1..$MAX_RODS rods" }
        return state.fold(0L) { total, rod -> total * 10L + rod.digit }
    }

    /** index 1 is nearest the beam; tapping toggles that bead and the beads nearer the beam. */
    fun tapEarth(rod: RodState, index: Int): RodState {
        require(index in 1..4) { "earth bead index must be from 1 to 4" }
        return rod.copy(earth = if (index <= rod.earth) index - 1 else index)
    }

    fun tapHeaven(rod: RodState): RodState = rod.copy(heaven = !rod.heaven)

    fun setRod(state: List<RodState>, rodIndex: Int, rod: RodState): List<RodState> {
        require(rodIndex in state.indices) { "rod index is outside the state" }
        return state.toMutableList().also { it[rodIndex] = rod }.toList()
    }

    private fun powerOfTen(exponent: Int): Long {
        var value = 1L
        repeat(exponent) { value *= 10L }
        return value
    }
}
