package com.mewori.app.domain.model

data class VoiceNoteItem(
    val id: Long = 0L,
    val epochDay: Long,
    val pageIndex: Int = 0,
    val title: String,
    val filePath: String,
    val durationMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val formattedDuration: String
        get() {
            val totalSec = (durationMillis / 1000L).coerceAtLeast(1L)
            val min = totalSec / 60L
            val sec = totalSec % 60L
            return "%02d:%02d".format(min, sec)
        }
}
