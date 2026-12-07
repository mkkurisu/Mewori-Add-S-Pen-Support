package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mewori.app.core.spen.SPenHardwareEventBus
import com.mewori.app.core.util.StrokeHitTest
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.SPenHoldAction
import com.mewori.app.domain.model.StrokePoint
import kotlin.math.abs

private data class CachedStrokePath(
    val width: Float,
    val refHeight: Float,
    val pointCount: Int,
    val path: Path,
    val avgPressure: Float,
    val hasVariablePressure: Boolean,
)

private const val MIN_POINT_DIST_SQ_PX = 6.25f

@Stable
class DrawingCanvasController internal constructor() {
    internal val activePoints = mutableStateListOf<StrokePoint>()
    internal var hasActiveInk by mutableStateOf(false)
    internal val recognitionStrokes = mutableStateListOf<DrawingStroke>()
    internal var activeStrokeTool by mutableStateOf(PenToolType.PEN)
    internal var pendingErasedIds by mutableStateOf<Set<Long>>(emptySet())
    internal var optimisticAddedStrokes by mutableStateOf<List<DrawingStroke>>(emptyList())
    internal var optimisticErasedIds by mutableStateOf<Set<Long>>(emptySet())
    private val pathCache = HashMap<Long, CachedStrokePath>()

    internal var hoverPosition by mutableStateOf<Offset?>(null)
    internal var isStylusHovering by mutableStateOf(false)
    internal var isStylusTouching by mutableStateOf(false)

    fun clearRecognitionStrokes() {
        recognitionStrokes.clear()
    }

    internal fun reconcilePersisted(strokes: List<DrawingStroke>) {
        val persistedIds = strokes.map { it.id }.toSet()
        if (optimisticAddedStrokes.isNotEmpty()) {
            optimisticAddedStrokes = optimisticAddedStrokes.filterNot { it.id in persistedIds }
        }
        if (optimisticErasedIds.isNotEmpty()) {
            optimisticErasedIds = optimisticErasedIds.filter { it in persistedIds }.toSet()
        }
        if (pathCache.size > 120) {
            val activeIds = persistedIds +
                optimisticAddedStrokes.map { it.id } +
                recognitionStrokes.map { it.id }
            pathCache.keys.retainAll(activeIds)
        }
    }

    internal fun clearHover() {
        hoverPosition = null
        isStylusHovering = false
        isStylusTouching = false
    }

    internal fun drawCachedStrokeInto(
        scope: DrawScope,
        stroke: DrawingStroke,
        refHeight: Float,
    ) {
        if (stroke.points.isEmpty()) return
        val w = scope.size.width
        val existing = pathCache[stroke.id]
        val entry = if (
            existing != null &&
            existing.width == w &&
            existing.refHeight == refHeight &&
            existing.pointCount == stroke.points.size
        ) {
            existing
        } else {
            val built = buildStrokePath(stroke.points, w, refHeight)
            pathCache[stroke.id] = built
            built
        }
        scope.renderStrokePath(stroke, entry, w, refHeight)
    }
}

@Composable
fun rememberDrawingCanvasController(): DrawingCanvasController {
    return remember { DrawingCanvasController() }
}

private fun resolveHoldOverrideTool(holdAction: SPenHoldAction): PenToolType? = when (holdAction) {
    SPenHoldAction.NONE -> null
    SPenHoldAction.TEMPORARY_ERASER -> PenToolType.ERASER
    SPenHoldAction.TEMPORARY_HIGHLIGHTER -> PenToolType.HIGHLIGHTER
    SPenHoldAction.TEMPORARY_PEN -> PenToolType.PEN
}

/**
 * Intercepts stylus and/or touch drawing gestures in [PointerEventPass.Initial] on a container
 * without blocking sibling scrolling, text editing, or sticker interactions when a pointer should
 * pass through (e.g., finger touches under palm rejection or stylus-to-text mode).
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.drawingStylusInput(
    controller: DrawingCanvasController,
    strokes: List<DrawingStroke>,
    isInteractive: Boolean,
    activeTool: PenToolType,
    activeColorArgb: Long,
    activeStrokeWidthDp: Float,
    eraseWholeStroke: Boolean,
    onStrokeCompleted: (DrawingStroke) -> Unit,
    onEraseWholeStrokes: (Set<Long>) -> Unit,
    onStrokeSound: ((PenToolType, Boolean) -> Unit)? = null,
    referenceHeightPx: Float? = null,
    sPenEnabled: Boolean = false,
    palmRejectionEnabled: Boolean = false,
    directStylusDrawEnabled: Boolean = false,
    stylusToTextCaptureEnabled: Boolean = false,
    onRecognitionStrokeCompleted: ((DrawingStroke) -> Unit)? = null,
    pressureSensitivityEnabled: Boolean = true,
    pressureSensitivity: Float = 1.0f,
    temporaryToolOverride: PenToolType? = null,
    holdAction: SPenHoldAction = SPenHoldAction.TEMPORARY_ERASER,
    toolWidths: Map<PenToolType, Float> = emptyMap(),
    onStylusButtonStateChanged: ((isPressed: Boolean, isTouching: Boolean) -> Unit)? = null,
    onStylusTouchStarted: (() -> Unit)? = null,
): Modifier = composed {
    val currentStrokes by rememberUpdatedState(strokes)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentTool by rememberUpdatedState(activeTool)
    val currentTempTool by rememberUpdatedState(temporaryToolOverride)
    val currentHoldAction by rememberUpdatedState(holdAction)
    val currentToolWidths by rememberUpdatedState(toolWidths)
    val currentColor by rememberUpdatedState(activeColorArgb)
    val currentWidth by rememberUpdatedState(activeStrokeWidthDp)
    val currentEraseWhole by rememberUpdatedState(eraseWholeStroke)
    val currentRefHeightPx by rememberUpdatedState(referenceHeightPx)
    val currentSPenEnabled by rememberUpdatedState(sPenEnabled)
    val currentPalmRejection by rememberUpdatedState(palmRejectionEnabled)
    val currentDirectStylusDraw by rememberUpdatedState(directStylusDrawEnabled)
    val currentStylusToTextCapture by rememberUpdatedState(stylusToTextCaptureEnabled)
    val currentOnRecognitionStroke by rememberUpdatedState(onRecognitionStrokeCompleted)
    val currentPressureEnabled by rememberUpdatedState(pressureSensitivityEnabled)
    val currentPressureSensitivity by rememberUpdatedState(pressureSensitivity)
    val currentOnComplete by rememberUpdatedState(onStrokeCompleted)
    val currentOnEraseWhole by rememberUpdatedState(onEraseWholeStrokes)
    val currentOnStrokeSound by rememberUpdatedState(onStrokeSound)
    val currentOnStylusTouchStarted by rememberUpdatedState(onStylusTouchStarted)

    LaunchedEffect(sPenEnabled) {
        if (!sPenEnabled) {
            controller.clearHover()
        }
    }

    val hoverModifier = if (sPenEnabled) {
        Modifier.pointerInput(controller, true) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val stylusChange = event.changes.firstOrNull {
                        it.type == PointerType.Stylus || it.type == PointerType.Eraser
                    }
                    if (stylusChange != null) {
                        when (event.type) {
                            PointerEventType.Enter,
                            PointerEventType.Move,
                            -> {
                                controller.hoverPosition = stylusChange.position
                                controller.isStylusTouching = stylusChange.pressed
                                controller.isStylusHovering = !stylusChange.pressed
                            }
                            PointerEventType.Press -> {
                                controller.hoverPosition = stylusChange.position
                                controller.isStylusTouching = true
                                controller.isStylusHovering = false
                            }
                            PointerEventType.Release -> {
                                controller.hoverPosition = stylusChange.position
                                controller.isStylusTouching = false
                                controller.isStylusHovering = true
                            }
                            PointerEventType.Exit -> {
                                controller.isStylusHovering = false
                                if (!controller.isStylusTouching) {
                                    controller.hoverPosition = null
                                }
                            }
                        }
                    } else if (event.type == PointerEventType.Exit && !controller.isStylusTouching) {
                        controller.clearHover()
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val canDrawStylusDirect = !isInteractive && sPenEnabled && directStylusDrawEnabled
    val canCaptureStylusToText = !isInteractive && sPenEnabled && stylusToTextCaptureEnabled
    val gestureActive = isInteractive || canDrawStylusDirect || canCaptureStylusToText

    val gestureModifier = if (gestureActive) {
        Modifier.pointerInput(controller, isInteractive, canDrawStylusDirect, canCaptureStylusToText) {
            awaitPointerEventScope {
                while (true) {
                    val initialEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val newlyPressed = initialEvent.changes.filter { it.pressed && !it.previousPressed }
                    if (newlyPressed.isEmpty()) continue

                    val stylusDown = newlyPressed.firstOrNull {
                        it.type == PointerType.Stylus || it.type == PointerType.Eraser
                    }
                    val allowTouchDraw = currentIsInteractive && !(currentSPenEnabled && currentPalmRejection)
                    val stylusCanAct = stylusDown != null &&
                        (currentIsInteractive || (currentSPenEnabled && (currentDirectStylusDraw || currentStylusToTextCapture)))
                    val down = when {
                        stylusCanAct -> stylusDown
                        allowTouchDraw -> newlyPressed.firstOrNull()
                        else -> null
                    } ?: continue

                    val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                    if (isStylus) {
                        currentOnStylusTouchStarted?.invoke()
                    }

                    val canvasW = size.width.toFloat().coerceAtLeast(1f)
                    val canvasH = size.height.toFloat().coerceAtLeast(1f)
                    val refH = (currentRefHeightPx ?: canvasH).coerceAtLeast(1f)
                    val maxNormY = (canvasH / refH).coerceAtLeast(1f)

                    val holdOverride = if (isStylus && currentSPenEnabled && SPenHardwareEventBus.isButtonCurrentlyPressed) {
                        resolveHoldOverrideTool(currentHoldAction)
                    } else {
                        null
                    }
                    val strokeTool = when {
                        down.type == PointerType.Eraser -> PenToolType.ERASER
                        else -> holdOverride ?: currentTempTool ?: currentTool
                    }
                    val isRecognitionCapture = isStylus &&
                        !currentIsInteractive &&
                        currentSPenEnabled &&
                        currentStylusToTextCapture &&
                        strokeTool != PenToolType.ERASER

                    val strokeWidth = when {
                        isRecognitionCapture -> 2.4f
                        strokeTool == currentTool -> currentWidth
                        else -> currentToolWidths[strokeTool] ?: strokeTool.defaultWidthDp
                    }
                    val hitRadiusNorm = ((strokeWidth.dp.toPx() * 0.5f) / minOf(canvasW, refH))
                        .coerceIn(0.01f, 0.08f)

                    fun mapPressure(raw: Float, stylus: Boolean): Float {
                        if (!stylus || !currentPressureEnabled || isRecognitionCapture) return 1f
                        val scaled = 0.35f + raw.coerceIn(0f, 1.5f) * 1.05f * currentPressureSensitivity
                        return scaled.coerceIn(0.3f, 1.8f)
                    }

                    var collectedPoints: List<StrokePoint> = emptyList()
                    var erasedIds: Set<Long> = emptySet()

                    try {
                        controller.activeStrokeTool = if (isRecognitionCapture) PenToolType.PEN else strokeTool
                        controller.activePoints.clear()
                        controller.pendingErasedIds = emptySet()
                        controller.hasActiveInk = strokeTool != PenToolType.ERASER
                        if (isStylus) {
                            controller.isStylusTouching = true
                            controller.isStylusHovering = false
                            controller.hoverPosition = down.position
                        }

                        var lastAddedPxX = down.position.x
                        var lastAddedPxY = down.position.y
                        val firstPoint = StrokePoint(
                            x = (down.position.x / canvasW).coerceIn(0f, 1f),
                            y = (down.position.y / refH).coerceIn(0f, maxNormY),
                            pressure = mapPressure(down.pressure, isStylus),
                        )
                        controller.activePoints.add(firstPoint)
                        var lastSoundX = down.position.x
                        var lastSoundY = down.position.y
                        if (strokeTool != PenToolType.ERASER && !isRecognitionCapture) {
                            currentOnStrokeSound?.invoke(strokeTool, true)
                        }

                        if (strokeTool == PenToolType.ERASER && currentEraseWhole) {
                            controller.pendingErasedIds = StrokeHitTest.findTouchedStrokeIds(
                                eraserPoints = listOf(firstPoint),
                                strokes = currentStrokes,
                                hitRadiusNorm = hitRadiusNorm,
                            )
                            if (controller.pendingErasedIds.isNotEmpty()) {
                                currentOnStrokeSound?.invoke(PenToolType.ERASER, true)
                            }
                        }
                        down.consume()
                        if (isStylus) {
                            initialEvent.changes.forEach { other ->
                                if (other.id != down.id && other.type == PointerType.Touch) {
                                    other.consume()
                                }
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (isStylus) {
                                event.changes.forEach { other ->
                                    if (other.id != down.id && other.type == PointerType.Touch) {
                                        other.consume()
                                    }
                                }
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (event.type == PointerEventType.Exit) {
                                    controller.isStylusHovering = false
                                    controller.hoverPosition = null
                                }
                                change.consume()
                                break
                            }

                            val changeIsStylus = change.type == PointerType.Stylus || change.type == PointerType.Eraser
                            if (changeIsStylus) {
                                controller.isStylusTouching = true
                                controller.hoverPosition = change.position
                            }
                            val pressure = mapPressure(change.pressure, changeIsStylus)

                            val batch = ArrayList<StrokePoint>(8)
                            val historicalPoints = change.historical
                            if (historicalPoints.isNotEmpty()) {
                                historicalPoints.forEach { hist ->
                                    val hdx = hist.position.x - lastAddedPxX
                                    val hdy = hist.position.y - lastAddedPxY
                                    if (hdx * hdx + hdy * hdy >= MIN_POINT_DIST_SQ_PX) {
                                        lastAddedPxX = hist.position.x
                                        lastAddedPxY = hist.position.y
                                        batch.add(
                                            StrokePoint(
                                                x = (hist.position.x / canvasW).coerceIn(0f, 1f),
                                                y = (hist.position.y / refH).coerceIn(0f, maxNormY),
                                                pressure = pressure,
                                            ),
                                        )
                                    }
                                }
                            }

                            val pdx = change.position.x - lastAddedPxX
                            val pdy = change.position.y - lastAddedPxY
                            if (pdx * pdx + pdy * pdy >= MIN_POINT_DIST_SQ_PX || batch.isEmpty()) {
                                lastAddedPxX = change.position.x
                                lastAddedPxY = change.position.y
                                batch.add(
                                    StrokePoint(
                                        x = (change.position.x / canvasW).coerceIn(0f, 1f),
                                        y = (change.position.y / refH).coerceIn(0f, maxNormY),
                                        pressure = pressure,
                                    ),
                                )
                            }

                            if (batch.isNotEmpty()) {
                                controller.activePoints.addAll(batch)
                            }

                            val dx = change.position.x - lastSoundX
                            val dy = change.position.y - lastSoundY
                            val movedEnough = (dx * dx + dy * dy) > 196f

                            if (strokeTool == PenToolType.ERASER && currentEraseWhole && batch.isNotEmpty()) {
                                val newlyTouched = StrokeHitTest.findTouchedStrokeIds(
                                    eraserPoints = batch,
                                    strokes = currentStrokes,
                                    hitRadiusNorm = hitRadiusNorm,
                                )
                                if (newlyTouched.isNotEmpty()) {
                                    controller.pendingErasedIds = controller.pendingErasedIds + newlyTouched
                                    lastSoundX = change.position.x
                                    lastSoundY = change.position.y
                                    currentOnStrokeSound?.invoke(PenToolType.ERASER, false)
                                }
                            } else if (movedEnough && !isRecognitionCapture) {
                                lastSoundX = change.position.x
                                lastSoundY = change.position.y
                                currentOnStrokeSound?.invoke(strokeTool, false)
                            }
                            change.consume()
                        }

                        collectedPoints = controller.activePoints.toList()
                        erasedIds = controller.pendingErasedIds
                    } finally {
                        controller.hasActiveInk = false
                        controller.activePoints.clear()
                        controller.pendingErasedIds = emptySet()
                        if (isStylus) {
                            controller.isStylusTouching = false
                        }
                    }

                    if (collectedPoints.isEmpty()) continue

                    when {
                        isRecognitionCapture -> {
                            val recStroke = DrawingStroke(
                                id = System.nanoTime(),
                                tool = PenToolType.PEN,
                                colorArgb = 0xFF3949ABL,
                                strokeWidthDp = 2.4f,
                                alpha = 0.9f,
                                points = collectedPoints,
                            )
                            controller.recognitionStrokes.add(recStroke)
                            currentOnRecognitionStroke?.invoke(recStroke)
                        }
                        strokeTool == PenToolType.ERASER && currentEraseWhole -> {
                            if (erasedIds.isNotEmpty()) {
                                controller.optimisticErasedIds = controller.optimisticErasedIds + erasedIds
                                currentOnEraseWhole(erasedIds)
                            }
                        }
                        strokeTool == PenToolType.ERASER -> {
                            val touchedAny = StrokeHitTest.touchesAnyStroke(
                                eraserPoints = collectedPoints,
                                strokes = currentStrokes,
                                hitRadiusNorm = hitRadiusNorm,
                            )
                            if (touchedAny) {
                                val eraserStroke = DrawingStroke(
                                    id = System.nanoTime(),
                                    tool = strokeTool,
                                    colorArgb = currentColor,
                                    strokeWidthDp = strokeWidth,
                                    alpha = strokeTool.defaultAlpha,
                                    points = collectedPoints,
                                )
                                controller.optimisticAddedStrokes = controller.optimisticAddedStrokes + eraserStroke
                                currentOnComplete(eraserStroke)
                            }
                        }
                        else -> {
                            val newStroke = DrawingStroke(
                                id = System.nanoTime(),
                                tool = strokeTool,
                                colorArgb = currentColor,
                                strokeWidthDp = strokeWidth,
                                alpha = strokeTool.defaultAlpha,
                                points = collectedPoints,
                            )
                            controller.optimisticAddedStrokes = controller.optimisticAddedStrokes + newStroke
                            currentOnComplete(newStroke)
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    this
        .then(hoverModifier)
        .then(gestureModifier)
}

@Composable
fun DrawingCanvasLayer(
    strokes: List<DrawingStroke>,
    activeTool: PenToolType,
    activeColorArgb: Long,
    activeStrokeWidthDp: Float,
    eraseWholeStroke: Boolean,
    controller: DrawingCanvasController = rememberDrawingCanvasController(),
    referenceHeightPx: Float? = null,
    sPenEnabled: Boolean = false,
    hoverPreviewEnabled: Boolean = true,
    temporaryToolOverride: PenToolType? = null,
    holdAction: SPenHoldAction = SPenHoldAction.TEMPORARY_ERASER,
    toolWidths: Map<PenToolType, Float> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(strokes) {
        controller.reconcilePersisted(strokes)
    }

    val hiddenIds = controller.pendingErasedIds + controller.optimisticErasedIds
    val persistedIds = remember(strokes) { strokes.map { it.id }.toSet() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        val refH = (referenceHeightPx ?: size.height).coerceAtLeast(1f)

        strokes.forEach { stroke ->
            if (stroke.id !in hiddenIds) {
                drawCachedStroke(stroke, refH, controller)
            }
        }

        controller.optimisticAddedStrokes.forEach { stroke ->
            if (stroke.id !in persistedIds && stroke.id !in hiddenIds) {
                drawCachedStroke(stroke, refH, controller)
            }
        }

        controller.recognitionStrokes.forEach { recStroke ->
            drawCachedStroke(recStroke, refH, controller)
        }

        if (controller.activePoints.isNotEmpty() && !(controller.activeStrokeTool == PenToolType.ERASER && eraseWholeStroke)) {
            val liveWidth = if (controller.activeStrokeTool != activeTool) {
                toolWidths[controller.activeStrokeTool] ?: controller.activeStrokeTool.defaultWidthDp
            } else {
                activeStrokeWidthDp
            }
            drawLiveStroke(
                DrawingStroke(
                    id = 0L,
                    tool = controller.activeStrokeTool,
                    colorArgb = activeColorArgb,
                    strokeWidthDp = liveWidth,
                    alpha = controller.activeStrokeTool.defaultAlpha,
                    points = controller.activePoints,
                ),
                refH = refH,
            )
        }

        val pointer = controller.hoverPosition
        if (sPenEnabled && pointer != null) {
            val instantHoldTool = if (SPenHardwareEventBus.isButtonCurrentlyPressed) {
                resolveHoldOverrideTool(holdAction)
            } else {
                null
            }
            val effectivePreviewTool = if (controller.isStylusTouching) {
                controller.activeStrokeTool
            } else {
                instantHoldTool ?: temporaryToolOverride ?: activeTool
            }
            val effectivePreviewWidthDp = if (effectivePreviewTool == activeTool) {
                activeStrokeWidthDp
            } else {
                toolWidths[effectivePreviewTool] ?: effectivePreviewTool.defaultWidthDp
            }

            if (effectivePreviewTool == PenToolType.ERASER) {
                val showEraserRing = controller.isStylusTouching ||
                    (hoverPreviewEnabled && controller.isStylusHovering)
                if (showEraserRing) {
                    val radiusPx = (effectivePreviewWidthDp.dp.toPx() * 0.5f)
                        .coerceAtLeast(3.dp.toPx())
                    drawCircle(
                        color = Color.Gray.copy(alpha = 0.14f),
                        radius = radiusPx,
                        center = pointer,
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = radiusPx + 1.dp.toPx(),
                        center = pointer,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = radiusPx,
                        center = pointer,
                        style = Stroke(width = 1.3.dp.toPx()),
                    )
                }
            } else if (hoverPreviewEnabled && controller.isStylusHovering && !controller.isStylusTouching) {
                val radiusPx = (effectivePreviewWidthDp.dp.toPx() * 0.5f).coerceAtLeast(3.dp.toPx())
                val previewColor = Color(activeColorArgb)
                drawCircle(
                    color = previewColor.copy(alpha = 0.22f),
                    radius = radiusPx,
                    center = pointer,
                )
                drawCircle(
                    color = previewColor.copy(alpha = 0.85f),
                    radius = radiusPx,
                    center = pointer,
                    style = Stroke(width = 1.3.dp.toPx()),
                )
            }
        }
    }
}

private fun DrawScope.drawCachedStroke(
    stroke: DrawingStroke,
    refHeight: Float,
    controller: DrawingCanvasController,
) {
    controller.drawCachedStrokeInto(this, stroke, refHeight)
}

private fun DrawScope.drawLiveStroke(
    stroke: DrawingStroke,
    refH: Float,
) {
    if (stroke.points.isEmpty()) return
    val built = buildStrokePath(stroke.points, size.width, refH)
    renderStrokePath(stroke, built, size.width, refH)
}

private fun buildStrokePath(
    points: List<StrokePoint>,
    width: Float,
    refHeight: Float,
): CachedStrokePath {
    var pressureSum = 0f
    var minP = Float.MAX_VALUE
    var maxP = Float.MIN_VALUE
    val path = Path().apply {
        val first = points[0]
        pressureSum += first.pressure
        minP = minOf(minP, first.pressure)
        maxP = maxOf(maxP, first.pressure)
        moveTo(first.x * width, first.y * refHeight)
        if (points.size == 1) {
            lineTo(first.x * width + 0.5f, first.y * refHeight + 0.5f)
        } else {
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                pressureSum += curr.pressure
                minP = minOf(minP, curr.pressure)
                maxP = maxOf(maxP, curr.pressure)
                val prevX = prev.x * width
                val prevY = prev.y * refHeight
                val currX = curr.x * width
                val currY = curr.y * refHeight
                quadraticTo(prevX, prevY, (prevX + currX) * 0.5f, (prevY + currY) * 0.5f)
            }
            val last = points[points.size - 1]
            lineTo(last.x * width, last.y * refHeight)
        }
    }
    val avgPressure = (pressureSum / points.size.toFloat()).coerceIn(0.4f, 1.8f)
    return CachedStrokePath(
        width = width,
        refHeight = refHeight,
        pointCount = points.size,
        path = path,
        avgPressure = avgPressure,
        hasVariablePressure = points.size >= 3 && (maxP - minP) > 0.08f,
    )
}

private fun DrawScope.renderStrokePath(
    stroke: DrawingStroke,
    cached: CachedStrokePath,
    width: Float,
    refHeight: Float,
) {
    val baseStrokePx = stroke.strokeWidthDp.dp.toPx()
    val (drawColor, blendMode, cap) = when (stroke.tool) {
        PenToolType.PEN -> Triple(
            Color(stroke.colorArgb).copy(alpha = stroke.alpha),
            BlendMode.SrcOver,
            StrokeCap.Round,
        )
        PenToolType.PENCIL -> Triple(
            Color(stroke.colorArgb).copy(alpha = (stroke.alpha * 0.72f).coerceIn(0.2f, 0.85f)),
            BlendMode.SrcOver,
            StrokeCap.Round,
        )
        PenToolType.HIGHLIGHTER -> Triple(
            Color(stroke.colorArgb).copy(alpha = stroke.alpha.coerceAtMost(0.42f)),
            BlendMode.SrcOver,
            StrokeCap.Butt,
        )
        PenToolType.ERASER -> Triple(
            Color.Transparent,
            BlendMode.Clear,
            StrokeCap.Round,
        )
    }

    if (cached.hasVariablePressure && (stroke.tool == PenToolType.PEN || stroke.tool == PenToolType.PENCIL)) {
        val pts = stroke.points
        var lastDrawnPressure = pts[0].pressure
        val segmentPath = Path()
        segmentPath.moveTo(pts[0].x * width, pts[0].y * refHeight)

        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val curr = pts[i]
            val midX = ((prev.x + curr.x) * 0.5f) * width
            val midY = ((prev.y + curr.y) * 0.5f) * refHeight
            segmentPath.quadraticTo(prev.x * width, prev.y * refHeight, midX, midY)

            val isLast = i == pts.lastIndex
            if (isLast) {
                segmentPath.lineTo(curr.x * width, curr.y * refHeight)
            }
            if (isLast || abs(curr.pressure - lastDrawnPressure) >= 0.06f) {
                val segPressure = ((lastDrawnPressure + curr.pressure) * 0.5f).coerceIn(0.35f, 1.8f)
                drawPath(
                    path = segmentPath,
                    color = drawColor,
                    style = Stroke(
                        width = baseStrokePx * segPressure,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                    blendMode = blendMode,
                )
                segmentPath.reset()
                segmentPath.moveTo(midX, midY)
                lastDrawnPressure = curr.pressure
            }
        }
        return
    }

    drawPath(
        path = cached.path,
        color = drawColor,
        style = Stroke(
            width = baseStrokePx * cached.avgPressure,
            cap = cap,
            join = StrokeJoin.Round,
        ),
        blendMode = blendMode,
    )
}
