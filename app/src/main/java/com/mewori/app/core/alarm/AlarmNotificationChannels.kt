package com.mewori.app.core.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes

object AlarmNotificationChannels {
    const val ALARM_CHANNEL_ID = "mewori_alarm_channel"
    const val MISSED_ALARM_CHANNEL_ID = "mewori_missed_alarm_channel"

    fun createAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Görev Alarmları",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Görev saati geldiğinde kilit ekranında sesli ve tam ekran hatırlatma gösterir."
            setSound(null, alarmAudioAttributes)
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val missedChannel = NotificationChannel(
            MISSED_ALARM_CHANNEL_ID,
            "Kaçırılan Hatırlatmalar",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Kapatılan veya kaçırılan görev alarmlarının özeti."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(missedChannel)
    }
}
