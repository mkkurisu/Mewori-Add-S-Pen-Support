package com.mewori.app

import android.app.Application
import com.mewori.app.core.alarm.AlarmNotificationChannels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MeworiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmNotificationChannels.createAll(this)
    }
}
