package com.rockscoder.abacuskids.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SorobanTest {
    @Test
    fun convertsEveryDigitToAndFromBeads() {
        for (digit in 0L..9L) {
            val beads = Soroban.numberToBeads(digit, 1)
            assertEquals(digit, Soroban.beadsToNumber(beads))
            assertEquals(digit.toInt(), beads.single().digit)
        }
    }

    @Test
    fun convertsMultiRodValuesAndPreservesLeadingZeroes() {
        assertEquals(
            listOf(RodState(), RodState(heaven = true, earth = 2), RodState(earth = 3)),
            Soroban.numberToBeads(53, 3)
        )
        assertEquals(53L, Soroban.beadsToNumber(Soroban.numberToBeads(53, 3)))
        assertEquals(999_999_999_999L, Soroban.beadsToNumber(Soroban.numberToBeads(999_999_999_999L, 12)))
    }

    @Test
    fun tappingEarthMatchesPwaToggleSemantics() {
        assertEquals(RodState(earth = 3), Soroban.tapEarth(RodState(earth = 1), 3))
        assertEquals(RodState(earth = 1), Soroban.tapEarth(RodState(earth = 3), 2))
        assertEquals(RodState(), Soroban.tapEarth(RodState(earth = 1), 1))
    }

    @Test
    fun heavenBeadTogglesWithoutChangingEarthBeads() {
        val active = Soroban.tapHeaven(RodState(earth = 2))
        assertTrue(active.heaven)
        assertEquals(2, active.earth)
        assertFalse(Soroban.tapHeaven(active).heaven)
    }

    @Test
    fun replacesOnlySelectedRod() {
        val before = Soroban.numberToBeads(123, 3)
        val after = Soroban.setRod(before, 1, RodState(heaven = true))
        assertEquals(listOf(RodState(earth = 1), RodState(heaven = true), RodState(earth = 3)), after)
        assertEquals(123L, Soroban.beadsToNumber(before))
    }

    @Test
    fun rejectsInvalidRodCountsValuesAndIndices() {
        assertThrows(IllegalArgumentException::class.java) { Soroban.emptyBeads(0) }
        assertThrows(IllegalArgumentException::class.java) { Soroban.numberToBeads(10, 1) }
        assertThrows(IllegalArgumentException::class.java) { Soroban.numberToBeads(-1, 2) }
        assertThrows(IllegalArgumentException::class.java) { Soroban.tapEarth(RodState(), 0) }
    }
}
