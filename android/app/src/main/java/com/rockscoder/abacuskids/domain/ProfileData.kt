package com.rockscoder.abacuskids.domain

data class DrillRecord(
    val sessions: Int = 0,
    val bestCorrect: Int = 0,
    val bestStars: Int = 0,
    val level: Int = 1,
    val totalCorrect: Int = 0,
    val totalAnswered: Int = 0
)
data class LessonStat(val correct: Int = 0, val total: Int = 0, val sessions: Int = 0)
data class Streak(val current: Int = 0, val best: Int = 0, val last: String? = null)
data class DayTime(val seconds: Int = 0, val sessions: Int = 0)

data class ChildProfile(
    val id: String,
    val name: String,
    val avatar: String,
    val track: Track = Track.JUNIOR,
    val completed: List<String> = emptyList(),
    val stars: Map<String, Int> = emptyMap(),
    val lessonStats: Map<String, LessonStat> = emptyMap(),
    val drills: Map<String, DrillRecord> = emptyMap(),
    val starsEarned: Int = 0,
    val unlockedOverride: List<String> = emptyList(),
    val streak: Streak = Streak(),
    val time: Map<String, DayTime> = emptyMap(),
    val dailyLimitMin: Int? = null
)

object ProfileRules {
    val avatars = listOf("🦊", "🐼", "🐯", "🐸", "🦄", "🐙", "🐵", "🦁")
    val limitOptions = listOf(10, 15, 20, 30, 45, 60)
    const val MAX_CHILDREN = 6
    const val KEEP_DAYS = 60
    const val MIN_SESSION_SECONDS = 10
    const val WEAK_BELOW = 0.7
    const val WEAK_MIN_ANSWERS = 5

    fun newProfile(id: String, name: String, avatar: String = avatars.first()): ChildProfile =
        ChildProfile(id, name.trim().take(20).ifBlank { "Explorer" }, avatar)

    fun updateStreak(streak: Streak, today: String): Streak {
        if (streak.last == today) return streak
        val current = if (streak.last == datePlus(today, -1)) streak.current + 1 else 1
        return Streak(current, maxOf(streak.best, current), today)
    }

    fun visibleStreak(streak: Streak, today: String): Int =
        if (streak.last == today || streak.last == datePlus(today, -1)) streak.current else 0

    fun addTime(profile: ChildProfile, date: String, seconds: Int): ChildProfile {
        val rounded = seconds
        if (rounded < MIN_SESSION_SECONDS) return profile
        val updated = profile.time.toMutableMap()
        val previous = updated[date] ?: DayTime()
        updated[date] = DayTime(previous.seconds + rounded, previous.sessions + 1)
        val retained = updated.keys.sorted().takeLast(KEEP_DAYS).associateWith { updated.getValue(it) }
        return profile.copy(time = retained)
    }

    fun applyLesson(profile: ChildProfile, lessonId: String, result: LessonResultData, today: String): ChildProfile {
        val previous = profile.lessonStats[lessonId] ?: LessonStat()
        return profile.copy(
            completed = if (result.mastered && lessonId !in profile.completed) profile.completed + lessonId else profile.completed,
            stars = profile.stars + (lessonId to maxOf(profile.stars[lessonId] ?: 0, result.stars)),
            lessonStats = profile.lessonStats + (lessonId to LessonStat(previous.correct + result.correct, previous.total + result.total, previous.sessions + 1)),
            starsEarned = profile.starsEarned + result.stars,
            streak = updateStreak(profile.streak, today)
        )
    }

    fun applyDrill(profile: ChildProfile, track: Track, summary: DrillSummaryData, today: String): ChildProfile {
        val key = "${track.name.lowercase()}:${summary.kind}"
        val previous = profile.drills[key] ?: DrillRecord()
        return profile.copy(
            drills = profile.drills + (key to DrillRecord(
                previous.sessions + 1, maxOf(previous.bestCorrect, summary.correct),
                maxOf(previous.bestStars, summary.stars), summary.level,
                previous.totalCorrect + summary.correct, previous.totalAnswered + summary.total
            )),
            starsEarned = profile.starsEarned + summary.stars,
            streak = updateStreak(profile.streak, today)
        )
    }

    fun limitReached(profile: ChildProfile, date: String): Boolean =
        profile.dailyLimitMin != null && (profile.time[date]?.seconds ?: 0) >= profile.dailyLimitMin * 60

    fun remainingSeconds(profile: ChildProfile, date: String): Int? = profile.dailyLimitMin?.let { limit ->
        (limit * 60 - (profile.time[date]?.seconds ?: 0)).coerceAtLeast(0)
    }

    fun weeklyActivity(profile: ChildProfile, ending: java.time.LocalDate): List<DailyActivity> =
        (6L downTo 0L).map { offset ->
            val date = ending.minusDays(offset).toString()
            val time = profile.time[date] ?: DayTime()
            DailyActivity(date, time.seconds, time.sessions)
        }

    fun weakSpots(profile: ChildProfile): List<WeakSpot> {
        val result = mutableListOf<WeakSpot>()
        profile.lessonStats.forEach { (id, stat) ->
            if (stat.total >= WEAK_MIN_ANSWERS && stat.correct.toDouble() / stat.total < WEAK_BELOW)
                result += WeakSpot("lesson", id, stat.correct.toDouble() / stat.total, stat.total)
        }
        profile.drills.forEach { (id, drill) ->
            if (drill.totalAnswered >= WEAK_MIN_ANSWERS && drill.totalCorrect.toDouble() / drill.totalAnswered < WEAK_BELOW)
                result += WeakSpot("practice", id, drill.totalCorrect.toDouble() / drill.totalAnswered, drill.totalAnswered)
        }
        return result.sortedBy { it.accuracy }
    }

    private fun datePlus(value: String, days: Long): String =
        java.time.LocalDate.parse(value).plusDays(days).toString()
}

data class LessonResultData(val stars: Int, val mastered: Boolean, val correct: Int, val total: Int)
data class DrillSummaryData(val kind: String, val correct: Int, val total: Int, val stars: Int, val level: Int)
data class WeakSpot(val kind: String, val id: String, val accuracy: Double, val answered: Int)
data class DailyActivity(val date: String, val seconds: Int, val sessions: Int)
