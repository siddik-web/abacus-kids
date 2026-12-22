package com.rockscoder.abacuskids

import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundTimeTrackerTest {
    @Test fun backgroundTimeIsExcluded() {
        val tracker = ForegroundTimeTracker()
        tracker.reset(nowMs = 1_000L, running = true)
        tracker.pause(nowMs = 6_000L)
        assertEquals(5_000L, tracker.elapsedMillis(nowMs = 100_000L))
        tracker.start(nowMs = 100_000L)
        assertEquals(8_000L, tracker.elapsedMillis(nowMs = 103_000L))
    }

    @Test fun repeatedPauseAndStartDoNotDoubleCount() {
        val tracker = ForegroundTimeTracker()
        tracker.reset(nowMs = 0L, running = true)
        tracker.pause(nowMs = 4_000L)
        tracker.pause(nowMs = 8_000L)
        tracker.start(nowMs = 10_000L)
        tracker.start(nowMs = 12_000L)
        tracker.pause(nowMs = 15_000L)
        assertEquals(9_000L, tracker.elapsedMillis(nowMs = 20_000L))
    }

    @Test fun resetClearsPreviousSession() {
        val tracker = ForegroundTimeTracker()
        tracker.reset(nowMs = 0L, running = true)
        tracker.pause(nowMs = 20_000L)
        tracker.reset(nowMs = 50_000L, running = false)
        assertEquals(0L, tracker.elapsedMillis(nowMs = 100_000L))
    }
}
