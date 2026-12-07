package com.mewori.app.domain.model

import kotlinx.serialization.Serializable

enum class DailyPageInputMode {
    TEXT,
    DRAW,
}

enum class PenToolType(
    @androidx.annotation.StringRes val labelRes: Int,
    val defaultWidthDp: Float,
    val defaultAlpha: Float,
) {
    PEN(com.mewori.app.R.string.pen_tool_pen, 3.2f, 1.0f),
    PENCIL(com.mewori.app.R.string.pen_tool_pencil, 2.4f, 0.72f),
    HIGHLIGHTER(com.mewori.app.R.string.pen_tool_highlighter, 16.0f, 0.36f),
    ERASER(com.mewori.app.R.string.pen_tool_eraser, 20.0f, 1.0f),
}

@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f,
    val tilt: Float = 0f,
)

@Serializable
data class DrawingStroke(
    val id: Long,
    val tool: PenToolType,
    val colorArgb: Long,
    val strokeWidthDp: Float,
    val alpha: Float,
    val points: List<StrokePoint>,
)

object MeworiPenPalette {
    val penColors: List<Long> = listOf(
        0xFF1E1A1A, // Kedi siyahı
        0xFF3A2D2C, // Kahve mürekkep
        0xFFD67A95, // Koyu sakura pembe
        0xFFF4A8BC, // Pastel pembe (fosforlu için harika)
        0xFFE87E84, // Mercan pembe
        0xFFF4CE74, // Parıltı sarısı
        0xFF7CB69D, // Pastel nane yeşili
        0xFF9C89C9, // Pastel lavanta
        0xFF7BA9D9, // Pastel gök mavisi
    )

    const val DEFAULT_PEN_COLOR: Long = 0xFF3A2D2C
    const val DEFAULT_HIGHLIGHTER_COLOR: Long = 0xFFF4A8BC

    fun parsePenPaletteCsv(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return penColors
        val tokens = raw.split(',').map { it.trim() }
        return penColors.mapIndexed { index, defaultColor ->
            val token = tokens.getOrNull(index)
            val parsed = token?.toLongOrNull()
            if (parsed != null) (parsed and 0xFFFFFFFFL) else defaultColor
        }
    }

    fun encodePenPaletteCsv(colors: List<Long>): String {
        return penColors.indices.joinToString(",") { index ->
            val value = colors.getOrNull(index) ?: penColors[index]
            (value and 0xFFFFFFFFL).toString()
        }
    }
}
