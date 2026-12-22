package com.rockscoder.abacuskids

/** Tracks only time spent while the lesson is in the foreground. */
internal class ForegroundTimeTracker {
    private var accumulatedMs: Long = 0L
    private var activeSinceMs: Long? = null

    fun reset(nowMs: Long, running: Boolean) {
        accumulatedMs = 0L
        activeSinceMs = if (running) nowMs else null
    }

    fun start(nowMs: Long) {
        if (activeSinceMs == null) activeSinceMs = nowMs
    }

    fun pause(nowMs: Long) {
        val started = activeSinceMs ?: return
        accumulatedMs += (nowMs - started).coerceAtLeast(0L)
        activeSinceMs = null
    }

    fun elapsedMillis(nowMs: Long): Long = accumulatedMs +
        (activeSinceMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L)
}
