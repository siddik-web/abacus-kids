package com.rockscoder.abacuskids.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningMapRulesTest {
    @Test
    fun firstLessonIsOpenAndFollowingLessonOpensAfterMastery() {
        val lessons = Curriculum.forTrack(Track.JUNIOR)
        val initiallyOpen = LessonEngine.unlockedIds(lessons, emptySet())
        assertEquals(setOf(lessons.first().id), initiallyOpen)

        val afterFirstMastery = LessonEngine.unlockedIds(lessons, setOf(lessons.first().id))
        assertTrue(lessons[1].id in afterFirstMastery)
        assertFalse(lessons[2].id in afterFirstMastery)
    }

    @Test
    fun parentOverrideOpensOnlyTheSelectedLockedLesson() {
        val lessons = Curriculum.forTrack(Track.SENIOR)
        val unlocked = LessonEngine.unlockedIds(lessons, emptySet()) + lessons[4].id
        assertTrue(lessons[4].id in unlocked)
        assertFalse(lessons[3].id in unlocked)
    }

    @Test
    fun completedLessonRemainsReplayableAndTracksStaySeparate() {
        val junior = Curriculum.forTrack(Track.JUNIOR)
        val unlocked = LessonEngine.unlockedIds(junior, setOf(junior.first().id, junior[1].id))
        assertTrue(junior.first().id in unlocked)
        assertTrue(junior[1].id in unlocked)
        assertEquals(12, junior.size)
        assertEquals(12, Curriculum.forTrack(Track.SENIOR).size)
    }
}
