package com.mewori.app.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

data class RecordedVoiceResult(
    val filePath: String,
    val durationMillis: Long,
)

class VoiceNoteRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMillis: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(epochDay: Long): Boolean {
        stopAndRelease()
        val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "voice_${epochDay}_${System.currentTimeMillis()}.m4a")

        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        return runCatching {
            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = instance
            outputFile = file
            startTimeMillis = System.currentTimeMillis()
            true
        }.getOrElse {
            runCatching { instance.release() }
            runCatching { if (file.exists()) file.delete() }
            false
        }
    }

    fun stopRecording(): RecordedVoiceResult? {
        val active = recorder ?: return null
        val file = outputFile
        val duration = (System.currentTimeMillis() - startTimeMillis).coerceAtLeast(500L)
        recorder = null
        outputFile = null

        return runCatching {
            active.stop()
            active.release()
            if (file != null && file.exists()) {
                RecordedVoiceResult(filePath = file.absolutePath, durationMillis = duration)
            } else {
                null
            }
        }.getOrElse {
            runCatching { active.release() }
            runCatching { file?.delete() }
            null
        }
    }

    fun stopAndRelease() {
        recorder?.run {
            runCatching { stop() }
            runCatching { release() }
        }
        recorder = null
        outputFile = null
    }
}

class VoiceNotePlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun play(
        filePath: String,
        onCompleted: () -> Unit,
    ): Boolean {
        stop()
        return runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(filePath)
                setOnCompletionListener {
                    stop()
                    onCompleted()
                }
                prepare()
                start()
            }
        }.onSuccess {
            mediaPlayer = it
        }.isSuccess
    }

    fun stop() {
        mediaPlayer?.run {
            runCatching {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null
    }
}
