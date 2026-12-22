package com.rockscoder.abacuskids.domain

import org.junit.Assert.*
import org.junit.Test

class ProfileRulesTest {
    @Test fun profileDefaultsAndNameSanitization() {
        val profile = ProfileRules.newProfile("kid-1", "   ")
        assertEquals("Explorer", profile.name)
        assertEquals(Track.JUNIOR, profile.track)
        assertEquals(0, profile.starsEarned)
        assertNull(profile.dailyLimitMin)
    }

    @Test fun streakContinuesOnlyOnConsecutiveLocalDates() {
        val first = ProfileRules.updateStreak(Streak(), "2026-12-20")
        val next = ProfileRules.updateStreak(first, "2026-12-21")
        val gap = ProfileRules.updateStreak(next, "2026-12-23")
        assertEquals(1, first.current)
        assertEquals(2, next.current)
        assertEquals(1, gap.current)
        assertEquals(2, gap.best)
        assertEquals(0, ProfileRules.visibleStreak(gap, "2026-12-25"))
    }

    @Test fun playTimeIgnoresShortSessionsAndRetainsSixtyDays() {
        val initial = ProfileRules.newProfile("kid-1", "A")
        assertSame(initial, ProfileRules.addTime(initial, "2026-12-22", 9))
        val logged = ProfileRules.addTime(initial, "2026-12-22", 30)
        assertEquals(DayTime(30, 1), logged.time["2026-12-22"])
        val many = (0..64).fold(initial) { profile, day ->
            ProfileRules.addTime(profile, java.time.LocalDate.of(2026, 1, 1).plusDays(day.toLong()).toString(), 10)
        }
        assertEquals(60, many.time.size)
    }

    @Test fun lessonAndDrillResultsAccumulateWithoutLosingBestScores() {
        val initial = ProfileRules.newProfile("kid-1", "A")
        val first = ProfileRules.applyLesson(initial, "j-01", LessonResultData(2, true, 4, 4), "2026-12-22")
        val second = ProfileRules.applyLesson(first, "j-01", LessonResultData(3, true, 3, 4), "2026-12-22")
        assertEquals(listOf("j-01"), second.completed)
        assertEquals(3, second.stars["j-01"])
        assertEquals(LessonStat(7, 8, 2), second.lessonStats["j-01"])
        assertEquals(5, second.starsEarned)

        val drill = ProfileRules.applyDrill(second, Track.JUNIOR, DrillSummaryData("flash", 8, 10, 2, 3), "2026-12-22")
        assertEquals(2, drill.drills["junior:flash"]!!.bestStars)
        assertEquals(8, drill.drills["junior:flash"]!!.totalCorrect)
    }

    @Test fun weeklyActivityReturnsSevenOrderedDaysIncludingEmptyDays() {
        val profile = ProfileRules.newProfile("kid-1", "A")
            .let { ProfileRules.addTime(it, "2026-12-20", 90) }
            .let { ProfileRules.addTime(it, "2026-12-23", 120) }
        val week = ProfileRules.weeklyActivity(profile, java.time.LocalDate.parse("2026-12-23"))
        assertEquals(7, week.size)
        assertEquals("2026-12-17", week.first().date)
        assertEquals("2026-12-23", week.last().date)
        assertEquals(90, week[3].seconds)
        assertEquals(0, week[0].seconds)
        assertEquals(1, week[3].sessions)
    }

    @Test fun timeLimitAndWeakSpotRulesMatchPwa() {
        val initial = ProfileRules.newProfile("kid-1", "A").copy(dailyLimitMin = 10)
        val logged = ProfileRules.addTime(initial, "2026-12-22", 600)
        assertTrue(ProfileRules.limitReached(logged, "2026-12-22"))
        assertEquals(0, ProfileRules.remainingSeconds(logged, "2026-12-22"))
        assertEquals(600, ProfileRules.remainingSeconds(initial, "2026-12-22"))
        val weak = logged.copy(lessonStats = mapOf("j-weak" to LessonStat(2, 6, 1)))
        assertEquals("j-weak", ProfileRules.weakSpots(weak).first().id)
    }
}
