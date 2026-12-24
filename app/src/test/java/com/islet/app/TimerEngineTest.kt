package com.islet.app

import com.islet.app.data.StopwatchState
import com.islet.app.data.TimerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {

    @Test
    fun startTimerSetsWallClockEndTime() {
        val now = 1_000_000L
        val state = TimerEngine.startTimer(60_000L, "Tea", now)
        assertTrue(state.isRunning)
        assertFalse(state.isPaused)
        assertFalse(state.isCompleted)
        assertEquals("Tea", state.label)
        assertEquals(now + 60_000L, state.endTimeEpochMs)
        assertEquals(60_000L, TimerEngine.computeRemainingMs(state, now))
    }

    @Test
    fun pauseAndResumePreserveRemainingTime() {
        val start = 10_000L
        val running = TimerEngine.startTimer(30_000L, "Focus", start)
        val paused = TimerEngine.pauseTimer(running, start + 12_000L)

        assertFalse(paused.isRunning)
        assertTrue(paused.isPaused)
        assertEquals(18_000L, paused.remainingMs)

        val resumed = TimerEngine.resumeTimer(paused, start + 50_000L)
        assertTrue(resumed.isRunning)
        assertFalse(resumed.isPaused)
        assertEquals(start + 68_000L, resumed.endTimeEpochMs)
        assertEquals(10_000L, TimerEngine.computeRemainingMs(resumed, start + 58_000L))
    }

    @Test
    fun tickCompletesTimerWhenExpired() {
        val start = 5_000L
        val running = TimerEngine.startTimer(5_000L, "Done Test", start)
        val finished = TimerEngine.tickTimer(running, start + 6_000L)

        assertFalse(finished.isRunning)
        assertFalse(finished.isPaused)
        assertTrue(finished.isCompleted)
        assertEquals(0L, finished.remainingMs)
    }

    @Test
    fun stopwatchTracksElapsedAcrossPauseAndResume() {
        val initial = StopwatchState()
        val running = TimerEngine.startStopwatch(initial, 1_000L)
        assertEquals(3_500L, TimerEngine.computeStopwatchElapsedMs(running, 4_500L))

        val paused = TimerEngine.pauseStopwatch(running, 6_000L)
        assertFalse(paused.isRunning)
        assertEquals(5_000L, paused.elapsedMs)

        val resumed = TimerEngine.startStopwatch(paused, 20_000L)
        assertEquals(7_500L, TimerEngine.computeStopwatchElapsedMs(resumed, 22_500L))

        val reset = TimerEngine.resetStopwatch()
        assertFalse(reset.isActive)
        assertEquals(0L, reset.elapsedMs)
    }
}
