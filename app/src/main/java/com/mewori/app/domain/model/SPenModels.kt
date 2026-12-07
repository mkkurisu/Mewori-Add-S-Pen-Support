package com.mewori.app.domain.model

import androidx.annotation.StringRes
import com.mewori.app.R

enum class SPenWritingMode(
    @StringRes val labelRes: Int,
) {
    DIRECT_HANDWRITING(R.string.spen_writing_mode_direct),
    STYLUS_TO_TEXT(R.string.spen_writing_mode_to_text);

    companion object {
        fun fromName(raw: String?): SPenWritingMode {
            if (raw.isNullOrBlank()) return DIRECT_HANDWRITING
            return entries.firstOrNull { it.name == raw } ?: DIRECT_HANDWRITING
        }
    }
}

enum class SPenHoldAction(
    @StringRes val labelRes: Int,
) {
    NONE(R.string.spen_action_none),
    TEMPORARY_ERASER(R.string.spen_hold_action_eraser),
    TEMPORARY_HIGHLIGHTER(R.string.spen_hold_action_highlighter),
    TEMPORARY_PEN(R.string.spen_hold_action_pen);

    companion object {
        fun fromName(raw: String?): SPenHoldAction {
            if (raw.isNullOrBlank()) return TEMPORARY_ERASER
            return entries.firstOrNull { it.name == raw } ?: TEMPORARY_ERASER
        }
    }
}

enum class SPenPressAction(
    @StringRes val labelRes: Int,
) {
    NONE(R.string.spen_action_none),
    TOGGLE_DRAWING_TOOLBAR(R.string.spen_press_action_toggle_toolbar),
    TOGGLE_ERASER(R.string.spen_press_action_toggle_eraser),
    PREVIOUS_COLOR(R.string.spen_press_action_previous_color),
    CYCLE_TOOL(R.string.spen_press_action_cycle_tool),
    UNDO(R.string.spen_press_action_undo),
    REDO(R.string.spen_press_action_redo),
    TOGGLE_INPUT_MODE(R.string.spen_press_action_toggle_input_mode),
    SWITCH_STYLUS_WRITING_MODE(R.string.spen_press_action_switch_writing_mode);

    companion object {
        fun fromName(raw: String?, fallback: SPenPressAction = NONE): SPenPressAction {
            if (raw.isNullOrBlank()) return fallback
            return entries.firstOrNull { it.name == raw } ?: fallback
        }
    }
}

data class SPenSettings(
    val enabled: Boolean = true,
    val defaultWritingMode: SPenWritingMode = SPenWritingMode.DIRECT_HANDWRITING,
    val palmRejectionEnabled: Boolean = true,
    val pressureSensitivityEnabled: Boolean = true,
    val pressureSensitivity: Float = 1.0f,
    val hoverPreviewEnabled: Boolean = true,
    val holdAction: SPenHoldAction = SPenHoldAction.TEMPORARY_ERASER,
    val singlePressAction: SPenPressAction = SPenPressAction.TOGGLE_DRAWING_TOOLBAR,
    val doublePressAction: SPenPressAction = SPenPressAction.UNDO,
    val customPenColors: List<Long> = MeworiPenPalette.penColors,
)
