package com.mewori.app.domain.model

data class DiaryEntry(
    val epochDay: Long,
    val title: String = "",
    val content: String = "",
    val mood: DailyMood? = null,
    val strokes: List<DrawingStroke> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val isBlank: Boolean
        get() = title.isBlank() && content.isBlank() && mood == null && strokes.isEmpty()
}
