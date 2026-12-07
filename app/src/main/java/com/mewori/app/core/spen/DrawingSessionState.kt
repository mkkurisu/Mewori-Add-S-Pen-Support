package com.mewori.app.core.spen

import com.mewori.app.domain.model.DailyPageInputMode
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.MeworiPenPalette
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.SPenHoldAction
import com.mewori.app.domain.model.SPenPressAction
import com.mewori.app.domain.model.SPenSettings
import com.mewori.app.domain.model.SPenWritingMode

data class DrawingUiState(
    val inputMode: DailyPageInputMode = DailyPageInputMode.TEXT,
    val isToolbarVisible: Boolean = false,
    val activeTool: PenToolType = PenToolType.PEN,
    val previousNonEraserTool: PenToolType = PenToolType.PEN,
    val temporaryToolOverride: PenToolType? = null,
    val activeColorArgb: Long = MeworiPenPalette.DEFAULT_PEN_COLOR,
    val previousColorArgb: Long? = null,
    val activeWidthDp: Float = PenToolType.PEN.defaultWidthDp,
    val toolWidths: Map<PenToolType, Float> = emptyMap(),
    val eraseWholeStroke: Boolean = false,
    val writingModeOverride: SPenWritingMode? = null,
    val palmRejectionOverride: Boolean? = null,
    val pressureEnabledOverride: Boolean? = null,
    val strokes: List<DrawingStroke> = emptyList(),
    val undoStack: List<List<DrawingStroke>> = emptyList(),
    val redoStack: List<List<DrawingStroke>> = emptyList(),
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun widthForTool(tool: PenToolType): Float {
        return toolWidths[tool] ?: if (tool == activeTool) activeWidthDp else tool.defaultWidthDp
    }

    fun effectiveWritingMode(global: SPenSettings): SPenWritingMode {
        return writingModeOverride ?: global.defaultWritingMode
    }

    fun effectivePalmRejection(global: SPenSettings): Boolean {
        return palmRejectionOverride ?: global.palmRejectionEnabled
    }

    fun effectivePressureEnabled(global: SPenSettings): Boolean {
        return pressureEnabledOverride ?: global.pressureSensitivityEnabled
    }
}

object DrawingSessionReducer {

    fun setInputMode(current: DrawingUiState, mode: DailyPageInputMode): DrawingUiState {
        return current.copy(
            inputMode = mode,
            isToolbarVisible = mode == DailyPageInputMode.DRAW,
        )
    }

    fun selectTool(current: DrawingUiState, tool: PenToolType): DrawingUiState {
        val nextColor = if (tool == PenToolType.HIGHLIGHTER &&
            current.activeColorArgb == MeworiPenPalette.DEFAULT_PEN_COLOR
        ) {
            MeworiPenPalette.DEFAULT_HIGHLIGHTER_COLOR
        } else {
            current.activeColorArgb
        }
        val prevNonEraser = if (tool != PenToolType.ERASER) {
            tool
        } else if (current.activeTool != PenToolType.ERASER) {
            current.activeTool
        } else {
            current.previousNonEraserTool
        }
        return current.copy(
            activeTool = tool,
            previousNonEraserTool = prevNonEraser,
            activeWidthDp = current.widthForTool(tool),
            activeColorArgb = nextColor,
            previousColorArgb = if (nextColor != current.activeColorArgb) current.activeColorArgb else current.previousColorArgb,
        )
    }

    fun setActiveWidth(current: DrawingUiState, widthDp: Float): DrawingUiState {
        return current.copy(
            activeWidthDp = widthDp,
            toolWidths = current.toolWidths + (current.activeTool to widthDp),
        )
    }

    fun selectColor(current: DrawingUiState, colorArgb: Long): DrawingUiState {
        val prevColor = if (colorArgb != current.activeColorArgb) {
            current.activeColorArgb
        } else {
            current.previousColorArgb
        }
        return current.copy(
            activeColorArgb = colorArgb,
            previousColorArgb = prevColor,
        )
    }

    fun applyHoldStart(current: DrawingUiState, holdAction: SPenHoldAction): DrawingUiState {
        val overrideTool = when (holdAction) {
            SPenHoldAction.NONE -> null
            SPenHoldAction.TEMPORARY_ERASER -> PenToolType.ERASER
            SPenHoldAction.TEMPORARY_HIGHLIGHTER -> PenToolType.HIGHLIGHTER
            SPenHoldAction.TEMPORARY_PEN -> PenToolType.PEN
        }
        return current.copy(temporaryToolOverride = overrideTool)
    }

    fun applyHoldEnd(current: DrawingUiState): DrawingUiState {
        return current.copy(temporaryToolOverride = null)
    }

    fun applyNonHistoryPressAction(
        current: DrawingUiState,
        action: SPenPressAction,
        globalSettings: SPenSettings,
    ): DrawingUiState {
        return when (action) {
            SPenPressAction.NONE,
            SPenPressAction.UNDO,
            SPenPressAction.REDO,
            -> current

            SPenPressAction.TOGGLE_DRAWING_TOOLBAR -> {
                current.copy(isToolbarVisible = !current.isToolbarVisible)
            }

            SPenPressAction.TOGGLE_ERASER -> {
                val targetTool = if (current.activeTool == PenToolType.ERASER) {
                    current.previousNonEraserTool
                } else {
                    PenToolType.ERASER
                }
                selectTool(current, targetTool)
            }

            SPenPressAction.PREVIOUS_COLOR -> {
                val previous = current.previousColorArgb ?: return current
                current.copy(
                    activeColorArgb = previous,
                    previousColorArgb = current.activeColorArgb,
                )
            }

            SPenPressAction.CYCLE_TOOL -> {
                val nextTool = when (current.activeTool) {
                    PenToolType.PEN -> PenToolType.PENCIL
                    PenToolType.PENCIL -> PenToolType.HIGHLIGHTER
                    PenToolType.HIGHLIGHTER, PenToolType.ERASER -> PenToolType.PEN
                }
                selectTool(current, nextTool)
            }

            SPenPressAction.TOGGLE_INPUT_MODE -> {
                val nextMode = if (current.inputMode == DailyPageInputMode.DRAW) {
                    DailyPageInputMode.TEXT
                } else {
                    DailyPageInputMode.DRAW
                }
                setInputMode(current, nextMode)
            }

            SPenPressAction.SWITCH_STYLUS_WRITING_MODE -> {
                val currentMode = current.effectiveWritingMode(globalSettings)
                val nextMode = if (currentMode == SPenWritingMode.DIRECT_HANDWRITING) {
                    SPenWritingMode.STYLUS_TO_TEXT
                } else {
                    SPenWritingMode.DIRECT_HANDWRITING
                }
                current.copy(writingModeOverride = nextMode)
            }
        }
    }
}
