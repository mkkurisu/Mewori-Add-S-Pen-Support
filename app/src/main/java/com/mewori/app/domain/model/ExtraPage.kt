package com.mewori.app.domain.model

data class ExtraPage(
    val id: Long = 0L,
    val epochDay: Long,
    val pageIndex: Int,
    val noteText: String = "",
    val strokes: List<DrawingStroke> = emptyList(),
    val updatedAtMillis: Long = 0L,
)
