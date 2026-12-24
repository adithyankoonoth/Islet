package com.islet.app

import android.app.Application
import com.islet.app.data.SettingsRepository
import com.islet.app.data.TimerRepository
import com.islet.app.util.NotificationHelper

class IsletApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var timerRepository: TimerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settingsRepository = SettingsRepository(this)
        timerRepository = TimerRepository(this)
        NotificationHelper.createChannels(this)
    }

    companion object {
        @Volatile
        lateinit var instance: IsletApp
            private set
    }
}
