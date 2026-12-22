package com.rockscoder.abacuskids.domain

enum class DrillKind { FLASH, RHYTHM, LISTENING }
data class DrillItem(val terms: List<Int>) {
    init { require(terms.isNotEmpty()) { "a drill item must contain at least one term" } }
}
data class LevelSpec(val rods: Int, val max: Int, val terms: Int)
data class RhythmTiming(val bpm: Int, val beats: Int, val beatMs: Int, val secondsPerItem: Double)

object DrillEngine {
    const val MAX_LEVEL = 5
    const val DEFAULT_DURATION_SECONDS = 180
    private val junior = listOf(
        LevelSpec(1, 9, 2), LevelSpec(1, 9, 3), LevelSpec(2, 9, 2),
        LevelSpec(2, 9, 3), LevelSpec(2, 99, 2)
    )
    private val senior = listOf(
        LevelSpec(2, 9, 2), LevelSpec(2, 99, 2), LevelSpec(3, 99, 3),
        LevelSpec(3, 999, 2), LevelSpec(3, 999, 3)
    )
    private val rhythmBpm = listOf(50, 60, 70, 80, 90)
    private val rhythmBeats = listOf(8, 8, 6, 6, 5)

    fun clampLevel(level: Int): Int = level.coerceIn(1, MAX_LEVEL)
    fun levelSpec(track: Track, level: Int): LevelSpec =
        (if (track == Track.JUNIOR) junior else senior)[clampLevel(level) - 1]

    fun makeTerms(spec: LevelSpec, length: Int, random: SeededRandom): List<Int> {
        require(spec.rods in 1..Soroban.MAX_RODS && spec.max >= 1 && length >= 1)
        val capacity = Soroban.maxValue(spec.rods).toInt()
        val first = random.nextInt(1, minOf(spec.max, capacity))
        val terms = mutableListOf(first)
        var running = first
        repeat(length - 1) {
            val canAdd = capacity - running >= 1
            val canSubtract = running >= 1
            val add = canAdd && (!canSubtract || random.nextDouble() < 0.5)
            if (add) {
                val term = random.nextInt(1, minOf(spec.max, capacity - running))
                terms += term
                running += term
            } else {
                val term = random.nextInt(1, minOf(spec.max, running))
                terms += -term
                running -= term
            }
        }
        return terms
    }

    fun makeItem(kind: DrillKind, track: Track, level: Int, random: SeededRandom): DrillItem {
        val spec = levelSpec(track, level)
        return when (kind) {
            DrillKind.FLASH -> {
                val minimum = if (spec.max >= 10) 10 else 1
                DrillItem(listOf(random.nextInt(minimum, minOf(spec.max, Soroban.maxValue(spec.rods).toInt()))))
            }
            DrillKind.RHYTHM -> DrillItem(makeTerms(spec, 2, random))
            DrillKind.LISTENING -> DrillItem(
                makeTerms(spec, minOf(5, 3 + (clampLevel(level) - 1) / 2), random)
            )
        }
    }

    fun answer(item: DrillItem): Int = item.terms.sum()
    fun startValue(kind: DrillKind, item: DrillItem): Int =
        if (kind == DrillKind.RHYTHM) item.terms.first() else 0

    fun text(item: DrillItem): String = item.terms.mapIndexed { index, term ->
        when {
            index == 0 -> term.toString()
            term < 0 -> "- ${-term}"
            else -> "+ $term"
        }
    }.joinToString(" ")

    fun termSpeech(item: DrillItem, index: Int): String {
        require(index in item.terms.indices)
        val term = item.terms[index]
        return if (index == 0) term.toString() else if (term < 0) "minus ${-term}" else "plus $term"
    }

    fun rhythmTiming(level: Int): RhythmTiming {
        val index = clampLevel(level) - 1
        val bpm = rhythmBpm[index]
        val beats = rhythmBeats[index]
        return RhythmTiming(bpm, beats, (60_000.0 / bpm).roundToInt(), beats * 60.0 / bpm)
    }

    /** recent answers are ordered oldest to newest; a level change resets the caller's streak window. */
    fun nextLevel(level: Int, recent: List<Boolean>, upAfter: Int = 4, downAfter: Int = 3): Int {
        require(upAfter > 0 && downAfter > 0)
        val current = clampLevel(level)
        val lastUp = recent.takeLast(upAfter)
        if (lastUp.size == upAfter && lastUp.all { it }) return minOf(MAX_LEVEL, current + 1)
        val lastDown = recent.takeLast(downAfter)
        if (lastDown.size == downAfter && lastDown.none { it }) return maxOf(1, current - 1)
        return current
    }

    fun streakSinceChange(recent: List<Boolean>, changedAt: Int): List<Boolean> {
        require(changedAt >= 0)
        return recent.drop(changedAt)
    }

    fun starsFor(correct: Int, total: Int): Int {
        if (total < 3) return 0
        val ratio = correct.toDouble() / total
        return when {
            ratio >= 0.9 -> 3
            ratio >= 0.7 -> 2
            ratio >= 0.4 -> 1
            else -> 0
        }
    }
}

/** Mulberry32 port: keeps seeded drill generation reproducible across the PWA and Kotlin. */
class SeededRandom(seed: Int) {
    private var state: Int = seed
    fun nextDouble(): Double {
        state += 0x6D2B79F5
        var value = state
        value = (value xor (value ushr 15)) * (value or 1)
        value = value xor (value + ((value xor (value ushr 7)) * (value or 61)))
        val unsigned = value xor (value ushr 14)
        return (unsigned.toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }
    fun nextInt(min: Int, max: Int): Int {
        require(min <= max)
        return min + floor(nextDouble() * (max - min + 1)).toInt()
    }
}

private fun Double.roundToInt(): Int = kotlin.math.roundToInt(this)
private fun floor(value: Double): Double = kotlin.math.floor(value)
