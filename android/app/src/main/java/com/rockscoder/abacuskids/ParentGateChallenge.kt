package com.rockscoder.abacuskids

import kotlin.random.Random

data class ParentGateChallenge(val first: Int, val second: Int) {
    val answer: Int get() = first * second
    val question: String get() = "What is $first × $second?"

    companion object {
        fun create(random: Random = Random.Default): ParentGateChallenge =
            ParentGateChallenge(random.nextInt(12, 20), random.nextInt(6, 10))
    }
}
