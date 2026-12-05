package com.mewori.app.domain.model

import androidx.annotation.StringRes
import com.mewori.app.R

enum class DailyMood(
    val id: String,
    @StringRes val labelRes: Int,
    val emoji: String,
    val colorArgb: Long,
) {
    HAPPY("happy", R.string.mood_happy, "😊", 0xFFF4CE74L),
    CALM("calm", R.string.mood_calm, "🌿", 0xFF9ED9BEL),
    LOVED("loved", R.string.mood_loved, "🌸", 0xFFF4A8BCL),
    TIRED("tired", R.string.mood_tired, "🌙", 0xFFCBB8EAL),
    STRESSED("stressed", R.string.mood_stressed, "🌧️", 0xFFA4BDD8L),
    SAD("sad", R.string.mood_sad, "💧", 0xFFE88D96L);

    companion object {
        fun fromId(id: String?): DailyMood? {
            if (id.isNullOrBlank()) return null
            return entries.firstOrNull { it.id == id }
        }
    }
}
