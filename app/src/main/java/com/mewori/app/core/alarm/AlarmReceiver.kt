package com.mewori.app.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mewori.app.domain.model.AlarmHistoryStatus
import com.mewori.app.domain.repository.AlarmHistoryRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

    @Inject
    lateinit var alarmHistoryRepository: AlarmHistoryRepository

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L)
        val historyId = intent.getLongExtra(AlarmExtras.EXTRA_HISTORY_ID, -1L)
        val title = intent.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE).orEmpty()
        val notes = intent.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        val epochDay = intent.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L)
        val soundUri = intent.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)

        when (intent.action) {
            AlarmExtras.ACTION_ALARM_TRIGGER -> {
                val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                    action = AlarmExtras.ACTION_ALARM_TRIGGER
                    putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
                    putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
                    putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
                    putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
                    putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            AlarmExtras.ACTION_ALARM_DISMISS -> {
                context.stopService(Intent(context, AlarmPlaybackService::class.java))
                if (historyId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            alarmHistoryRepository.updateStatus(historyId, AlarmHistoryStatus.DISMISSED)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            AlarmExtras.ACTION_ALARM_SNOOZE -> {
                context.stopService(Intent(context, AlarmPlaybackService::class.java))
                if (taskId > 0L) {
                    alarmScheduler.scheduleSnooze(
                        taskId = taskId,
                        title = title,
                        notes = notes,
                        epochDay = epochDay,
                        soundUri = soundUri,
                    )
                }
                if (historyId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            alarmHistoryRepository.updateStatus(historyId, AlarmHistoryStatus.SNOOZED)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
