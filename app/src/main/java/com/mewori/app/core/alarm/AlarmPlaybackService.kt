package com.mewori.app.core.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mewori.app.R
import com.mewori.app.domain.repository.AlarmHistoryRepository
import com.mewori.app.feature.alarm.AlarmAlertActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmPlaybackService : Service() {

    @Inject
    lateinit var alarmHistoryRepository: AlarmHistoryRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.app_name)
        val notes = intent?.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        val epochDay = intent?.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L) ?: 0L
        val soundUriString = intent?.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)

        val initialNotification = buildAlarmNotification(
            taskId = taskId,
            historyId = -1L,
            title = title,
            notes = notes,
            epochDay = epochDay,
            soundUri = soundUriString,
        )

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, initialNotification, serviceType)

        serviceScope.launch {
            val historyId = alarmHistoryRepository.recordTriggeredAlarm(
                taskId = taskId,
                epochDay = epochDay,
                title = title,
                notes = notes,
            )
            val updatedNotification = buildAlarmNotification(
                taskId = taskId,
                historyId = historyId,
                title = title,
                notes = notes,
                epochDay = epochDay,
                soundUri = soundUriString,
            )
            ServiceCompat.startForeground(
                this@AlarmPlaybackService,
                FOREGROUND_NOTIFICATION_ID,
                updatedNotification,
                serviceType,
            )
        }

        startAlarmSound(soundUriString)
        startVibration()

        timeoutHandler.removeCallbacks(autoStopRunnable)
        timeoutHandler.postDelayed(autoStopRunnable, AUTO_STOP_TIMEOUT_MS)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timeoutHandler.removeCallbacks(autoStopRunnable)
        stopAlarmSound()
        stopVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildAlarmNotification(
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
    ) = NotificationCompat.Builder(this, AlarmNotificationChannels.ALARM_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_alarm_notification)
        .setContentTitle(title)
        .setContentText(
            notes.ifBlank { getString(R.string.alarm_notification_default_text) },
        )
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setAutoCancel(false)
        .setFullScreenIntent(
            createFullScreenPendingIntent(taskId, historyId, title, notes, epochDay, soundUri),
            true,
        )
        .addAction(
            0,
            getString(R.string.alarm_action_dismiss),
            createActionPendingIntent(
                action = AlarmExtras.ACTION_ALARM_DISMISS,
                requestCode = REQUEST_CODE_DISMISS,
                taskId = taskId,
                historyId = historyId,
                title = title,
                notes = notes,
                epochDay = epochDay,
                soundUri = soundUri,
            ),
        )
        .addAction(
            0,
            getString(R.string.alarm_action_snooze),
            createActionPendingIntent(
                action = AlarmExtras.ACTION_ALARM_SNOOZE,
                requestCode = REQUEST_CODE_SNOOZE,
                taskId = taskId,
                historyId = historyId,
                title = title,
                notes = notes,
                epochDay = epochDay,
                soundUri = soundUri,
            ),
        )
        .build()

    private fun createFullScreenPendingIntent(
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
    ): PendingIntent {
        val fullScreenIntent = Intent(this, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_FULL_SCREEN,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createActionPendingIntent(
        action: String,
        requestCode: Int,
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
    ): PendingIntent {
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
        }
        return PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun startAlarmSound(soundUriString: String?) {
        stopAlarmSound()
        val candidateUri = soundUriString?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setDataSource(applicationContext, candidateUri)
                isLooping = true
                prepare()
                start()
            }
        }.onSuccess { player ->
            mediaPlayer = player
        }.onFailure {
            val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    setDataSource(applicationContext, fallbackUri)
                    isLooping = true
                    prepare()
                    start()
                }
            }.onSuccess { fallbackPlayer ->
                mediaPlayer = fallbackPlayer
            }
        }
    }

    private fun stopAlarmSound() {
        mediaPlayer?.run {
            runCatching {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null
    }

    private fun startVibration() {
        val activeVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        } ?: return

        vibrator = activeVibrator
        if (activeVibrator.hasVibrator()) {
            val pattern = longArrayOf(0L, 450L, 450L)
            activeVibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    companion object {
        const val FOREGROUND_NOTIFICATION_ID = 4001
        private const val REQUEST_CODE_FULL_SCREEN = 4002
        private const val REQUEST_CODE_DISMISS = 4003
        private const val REQUEST_CODE_SNOOZE = 4004
        private const val AUTO_STOP_TIMEOUT_MS = 60_000L
    }
}
