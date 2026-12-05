package com.mewori.app.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.mewori.app.R

class PageTurnSoundPlayer(context: Context) {

    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    private var isLoaded: Boolean = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == soundId) {
                isLoaded = true
            }
        }

        soundId = pool.load(context.applicationContext, R.raw.sfx_page_turn, 1)
        soundPool = pool
    }

    fun play() {
        val pool = soundPool ?: return
        if (!isLoaded || soundId == 0) return
        pool.play(soundId, 0.26f, 0.26f, 1, 0, 1.0f)
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        soundId = 0
        isLoaded = false
    }
}
