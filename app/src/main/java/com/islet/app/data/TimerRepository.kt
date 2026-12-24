package com.islet.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TimerRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _timer = MutableStateFlow(loadTimer())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    private val _stopwatch = MutableStateFlow(loadStopwatch())
    val stopwatch: StateFlow<StopwatchState> = _stopwatch.asStateFlow()

    val currentTimer: TimerState get() = _timer.value
    val currentStopwatch: StopwatchState get() = _stopwatch.value

    fun saveTimer(state: TimerState) {
        _timer.value = state
        prefs.edit()
            .putString(KEY_T_ID, state.id)
            .putString(KEY_T_LABEL, state.label)
            .putLong(KEY_T_TOTAL, state.totalDurationMs)
            .putLong(KEY_T_REMAINING, state.remainingMs)
            .putLong(KEY_T_END, state.endTimeEpochMs)
            .putBoolean(KEY_T_RUNNING, state.isRunning)
            .putBoolean(KEY_T_PAUSED, state.isPaused)
            .putBoolean(KEY_T_COMPLETED, state.isCompleted)
            .apply()
    }

    fun saveStopwatch(state: StopwatchState) {
        _stopwatch.value = state
        prefs.edit()
            .putLong(KEY_S_ELAPSED, state.elapsedMs)
            .putLong(KEY_S_STARTED, state.startedAtEpochMs)
            .putBoolean(KEY_S_RUNNING, state.isRunning)
            .apply()
    }

    fun reloadFromDisk() {
        _timer.value = loadTimer()
        _stopwatch.value = loadStopwatch()
    }

    private fun loadTimer(): TimerState {
        val id = prefs.getString(KEY_T_ID, "default") ?: "default"
        val label = prefs.getString(KEY_T_LABEL, "Timer") ?: "Timer"
        val total = prefs.getLong(KEY_T_TOTAL, 0L)
        val remaining = prefs.getLong(KEY_T_REMAINING, 0L)
        val end = prefs.getLong(KEY_T_END, 0L)
        val running = prefs.getBoolean(KEY_T_RUNNING, false)
        val paused = prefs.getBoolean(KEY_T_PAUSED, false)
        val completed = prefs.getBoolean(KEY_T_COMPLETED, false)
        val raw = TimerState(id, label, total, remaining, end, running, paused, completed)
        return TimerEngine.tickTimer(raw, System.currentTimeMillis())
    }

    private fun loadStopwatch(): StopwatchState {
        return StopwatchState(
            elapsedMs = prefs.getLong(KEY_S_ELAPSED, 0L),
            startedAtEpochMs = prefs.getLong(KEY_S_STARTED, 0L),
            isRunning = prefs.getBoolean(KEY_S_RUNNING, false)
        )
    }

    companion object {
        private const val PREFS_NAME = "islet_timers"
        private const val KEY_T_ID = "timer_id"
        private const val KEY_T_LABEL = "timer_label"
        private const val KEY_T_TOTAL = "timer_total"
        private const val KEY_T_REMAINING = "timer_remaining"
        private const val KEY_T_END = "timer_end"
        private const val KEY_T_RUNNING = "timer_running"
        private const val KEY_T_PAUSED = "timer_paused"
        private const val KEY_T_COMPLETED = "timer_completed"

        private const val KEY_S_ELAPSED = "sw_elapsed"
        private const val KEY_S_STARTED = "sw_started"
        private const val KEY_S_RUNNING = "sw_running"
    }
}
