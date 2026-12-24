package com.islet.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.islet.app.data.BatteryInfo

class BatteryMonitor(
    private val context: Context,
    private val onBatteryChanged: (BatteryInfo) -> Unit
) {

    private var registered = false
    private var lastChargingState: Boolean? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val info = extractBatteryInfo(intent, triggerEvent = intent.action != Intent.ACTION_BATTERY_CHANGED)
            if (info != null) {
                onBatteryChanged(info)
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val sticky = context.registerReceiver(receiver, filter)
        registered = true
        sticky?.let {
            extractBatteryInfo(it, triggerEvent = false)?.let(onBatteryChanged)
        }
    }

    fun stop() {
        if (!registered) return
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
        registered = false
    }

    private fun extractBatteryInfo(intent: Intent, triggerEvent: Boolean): BatteryInfo? {
        val batteryIntent = if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
            intent
        } else {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } ?: return null

        val levelRaw = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (levelRaw < 0) return null
        val level = ((levelRaw * 100f) / scale).toInt().coerceIn(0, 100)

        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            intent.action == Intent.ACTION_POWER_CONNECTED
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || (isCharging && level >= 100)
        val isLow = !isCharging && level <= 20
        val tempTenths = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)

        val stateChanged = lastChargingState != null && lastChargingState != isCharging
        lastChargingState = isCharging
        val eventTime = if (triggerEvent || stateChanged) System.currentTimeMillis() else 0L

        return BatteryInfo(
            level = level,
            isCharging = isCharging,
            isFull = isFull,
            isLow = isLow,
            temperatureC = tempTenths / 10f,
            lastEventEpochMs = eventTime
        )
    }
}
