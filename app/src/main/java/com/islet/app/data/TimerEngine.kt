package com.islet.app.data

object TimerEngine {

    fun startTimer(durationMs: Long, label: String, nowEpochMs: Long): TimerState {
        val safeDuration = durationMs.coerceAtLeast(1000L)
        val cleanLabel = label.trim().ifEmpty { "Timer" }
        return TimerState(
            id = "timer_$nowEpochMs",
            label = cleanLabel,
            totalDurationMs = safeDuration,
            remainingMs = safeDuration,
            endTimeEpochMs = nowEpochMs + safeDuration,
            isRunning = true,
            isPaused = false,
            isCompleted = false
        )
    }

    fun computeRemainingMs(state: TimerState, nowEpochMs: Long): Long {
        if (state.isCompleted) return 0L
        if (!state.isRunning) return state.remainingMs.coerceAtLeast(0L)
        return (state.endTimeEpochMs - nowEpochMs).coerceAtLeast(0L)
    }

    fun tickTimer(state: TimerState, nowEpochMs: Long): TimerState {
        if (!state.isRunning) return state
        val remaining = computeRemainingMs(state, nowEpochMs)
        return if (remaining <= 0L) {
            state.copy(
                remainingMs = 0L,
                isRunning = false,
                isPaused = false,
                isCompleted = true
            )
        } else {
            state.copy(remainingMs = remaining)
        }
    }

    fun pauseTimer(state: TimerState, nowEpochMs: Long): TimerState {
        if (!state.isRunning) return state
        val remaining = computeRemainingMs(state, nowEpochMs)
        if (remaining <= 0L) {
            return state.copy(remainingMs = 0L, isRunning = false, isPaused = false, isCompleted = true)
        }
        return state.copy(
            remainingMs = remaining,
            endTimeEpochMs = 0L,
            isRunning = false,
            isPaused = true,
            isCompleted = false
        )
    }

    fun resumeTimer(state: TimerState, nowEpochMs: Long): TimerState {
        if (!state.isPaused || state.remainingMs <= 0L) return state
        return state.copy(
            endTimeEpochMs = nowEpochMs + state.remainingMs,
            isRunning = true,
            isPaused = false,
            isCompleted = false
        )
    }

    fun cancelTimer(): TimerState = TimerState()

    fun startStopwatch(current: StopwatchState, nowEpochMs: Long): StopwatchState {
        if (current.isRunning) return current
        return current.copy(
            startedAtEpochMs = nowEpochMs,
            isRunning = true
        )
    }

    fun computeStopwatchElapsedMs(state: StopwatchState, nowEpochMs: Long): Long {
        if (!state.isRunning) return state.elapsedMs.coerceAtLeast(0L)
        val delta = (nowEpochMs - state.startedAtEpochMs).coerceAtLeast(0L)
        return state.elapsedMs + delta
    }

    fun pauseStopwatch(state: StopwatchState, nowEpochMs: Long): StopwatchState {
        if (!state.isRunning) return state
        return StopwatchState(
            elapsedMs = computeStopwatchElapsedMs(state, nowEpochMs),
            startedAtEpochMs = 0L,
            isRunning = false
        )
    }

    fun resetStopwatch(): StopwatchState = StopwatchState()
}
