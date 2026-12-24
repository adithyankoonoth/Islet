package com.islet.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.islet.app.data.TimerEngine
import com.islet.app.data.TimerRepository

class TimerController(
    private val context: Context,
    private val timerRepository: TimerRepository
) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun startTimer(durationMs: Long, label: String = "Timer") {
        val state = TimerEngine.startTimer(durationMs, label, System.currentTimeMillis())
        timerRepository.saveTimer(state)
        scheduleAlarm(state.endTimeEpochMs, state.label)
    }

    fun pauseTimer() {
        val next = TimerEngine.pauseTimer(timerRepository.currentTimer, System.currentTimeMillis())
        timerRepository.saveTimer(next)
        cancelAlarm()
    }

    fun resumeTimer() {
        val next = TimerEngine.resumeTimer(timerRepository.currentTimer, System.currentTimeMillis())
        timerRepository.saveTimer(next)
        if (next.isRunning) {
            scheduleAlarm(next.endTimeEpochMs, next.label)
        }
    }

    fun cancelTimer() {
        timerRepository.saveTimer(TimerEngine.cancelTimer())
        cancelAlarm()
    }

    fun rescheduleIfNeeded() {
        val state = TimerEngine.tickTimer(timerRepository.currentTimer, System.currentTimeMillis())
        timerRepository.saveTimer(state)
        if (state.isRunning) {
            scheduleAlarm(state.endTimeEpochMs, state.label)
        }
    }

    fun startStopwatch() {
        val next = TimerEngine.startStopwatch(timerRepository.currentStopwatch, System.currentTimeMillis())
        timerRepository.saveStopwatch(next)
    }

    fun pauseStopwatch() {
        val next = TimerEngine.pauseStopwatch(timerRepository.currentStopwatch, System.currentTimeMillis())
        timerRepository.saveStopwatch(next)
    }

    fun resetStopwatch() {
        timerRepository.saveStopwatch(TimerEngine.resetStopwatch())
    }

    private fun scheduleAlarm(triggerAtEpochMs: Long, label: String) {
        val pi = buildAlarmPendingIntent(label)
        try {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pi)
        } catch (_: SecurityException) {
            alarmManager?.set(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pi)
        }
    }

    private fun cancelAlarm() {
        alarmManager?.cancel(buildAlarmPendingIntent("Timer"))
    }

    private fun buildAlarmPendingIntent(label: String): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_TIMER_DONE
            putExtra(TimerAlarmReceiver.EXTRA_LABEL, label)
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val ALARM_REQUEST_CODE = 2001
    }
}
