package com.rockscoder.abacuskids

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParentGateChallengeTest {
    @Test
    fun generatedQuestionsStayInOriginalParentGateRanges() {
        repeat(100) {
            val challenge = ParentGateChallenge.create(Random(it))
            assertTrue(challenge.first in 12..19)
            assertTrue(challenge.second in 6..9)
            assertEquals(challenge.first * challenge.second, challenge.answer)
        }
    }
}
