package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.mewori.app.core.util.StrokeHitTest
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.StrokePoint

@Composable
fun DrawingCanvasLayer(
    strokes: List<DrawingStroke>,
    isInteractive: Boolean,
    activeTool: PenToolType,
    activeColorArgb: Long,
    activeStrokeWidthDp: Float,
    eraseWholeStroke: Boolean,
    onStrokeCompleted: (DrawingStroke) -> Unit,
    onEraseWholeStrokes: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    var pendingErasedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var optimisticAddedStrokes by remember { mutableStateOf<List<DrawingStroke>>(emptyList()) }
    var optimisticErasedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LaunchedEffect(strokes) {
        val persistedIds = strokes.map { it.id }.toSet()
        if (optimisticAddedStrokes.isNotEmpty()) {
            optimisticAddedStrokes = optimisticAddedStrokes.filterNot { it.id in persistedIds }
        }
        if (optimisticErasedIds.isNotEmpty()) {
            optimisticErasedIds = optimisticErasedIds.filter { it in persistedIds }.toSet()
        }
    }

    val currentStrokes by rememberUpdatedState(strokes)
    val currentTool by rememberUpdatedState(activeTool)
    val currentColor by rememberUpdatedState(activeColorArgb)
    val currentWidth by rememberUpdatedState(activeStrokeWidthDp)
    val currentEraseWhole by rememberUpdatedState(eraseWholeStroke)
    val currentOnComplete by rememberUpdatedState(onStrokeCompleted)
    val currentOnEraseWhole by rememberUpdatedState(onEraseWholeStrokes)

    val gestureModifier = if (isInteractive) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val canvasW = size.width.toFloat().coerceAtLeast(1f)
                val canvasH = size.height.toFloat().coerceAtLeast(1f)
                val hitRadiusNorm = ((currentWidth.dp.toPx() * 0.65f) / minOf(canvasW, canvasH))
                    .coerceIn(0.02f, 0.08f)

                val downPressure = if (down.type == PointerType.Stylus) {
                    down.pressure.coerceIn(0.4f, 1.5f)
                } else {
                    1f
                }

                activePoints.clear()
                pendingErasedIds = emptySet()

                val firstPoint = StrokePoint(
                    x = (down.position.x / canvasW).coerceIn(0f, 1f),
                    y = (down.position.y / canvasH).coerceIn(0f, 1f),
                    pressure = downPressure,
                )
                activePoints.add(firstPoint)

                if (currentTool == PenToolType.ERASER && currentEraseWhole) {
                    pendingErasedIds = StrokeHitTest.findTouchedStrokeIds(
                        eraserPoints = listOf(firstPoint),
                        strokes = currentStrokes,
                        hitRadiusNorm = hitRadiusNorm,
                    )
                }
                down.consume()

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    val pressure = if (change.type == PointerType.Stylus) {
                        change.pressure.coerceIn(0.4f, 1.5f)
                    } else {
                        1f
                    }
                    val nextPoint = StrokePoint(
                        x = (change.position.x / canvasW).coerceIn(0f, 1f),
                        y = (change.position.y / canvasH).coerceIn(0f, 1f),
                        pressure = pressure,
                    )
                    activePoints.add(nextPoint)

                    if (currentTool == PenToolType.ERASER && currentEraseWhole) {
                        val newlyTouched = StrokeHitTest.findTouchedStrokeIds(
                            eraserPoints = listOf(nextPoint),
                            strokes = currentStrokes,
                            hitRadiusNorm = hitRadiusNorm,
                        )
                        if (newlyTouched.isNotEmpty()) {
                            pendingErasedIds = pendingErasedIds + newlyTouched
                        }
                    }
                    change.consume()
                }

                val collectedPoints = activePoints.toList()
                val tool = currentTool
                val erasedIds = pendingErasedIds
                activePoints.clear()
                pendingErasedIds = emptySet()

                if (collectedPoints.isEmpty()) return@awaitEachGesture

                when {
                    tool == PenToolType.ERASER && currentEraseWhole -> {
                        if (erasedIds.isNotEmpty()) {
                            optimisticErasedIds = optimisticErasedIds + erasedIds
                            currentOnEraseWhole(erasedIds)
                        }
                    }
                    tool == PenToolType.ERASER -> {
                        val touchedAny = StrokeHitTest.touchesAnyStroke(
                            eraserPoints = collectedPoints,
                            strokes = currentStrokes,
                            hitRadiusNorm = hitRadiusNorm,
                        )
                        if (touchedAny) {
                            val eraserStroke = DrawingStroke(
                                id = System.nanoTime(),
                                tool = tool,
                                colorArgb = currentColor,
                                strokeWidthDp = currentWidth,
                                alpha = tool.defaultAlpha,
                                points = collectedPoints,
                            )
                            optimisticAddedStrokes = optimisticAddedStrokes + eraserStroke
                            currentOnComplete(eraserStroke)
                        }
                    }
                    else -> {
                        val newStroke = DrawingStroke(
                            id = System.nanoTime(),
                            tool = tool,
                            colorArgb = currentColor,
                            strokeWidthDp = currentWidth,
                            alpha = tool.defaultAlpha,
                            points = collectedPoints,
                        )
                        optimisticAddedStrokes = optimisticAddedStrokes + newStroke
                        currentOnComplete(newStroke)
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val hiddenIds = pendingErasedIds + optimisticErasedIds
    val persistedIds = remember(strokes) { strokes.map { it.id }.toSet() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .then(gestureModifier),
    ) {
        strokes.forEach { stroke ->
            if (stroke.id !in hiddenIds) {
                drawStroke(stroke)
            }
        }

        optimisticAddedStrokes.forEach { stroke ->
            if (stroke.id !in persistedIds && stroke.id !in hiddenIds) {
                drawStroke(stroke)
            }
        }

        if (activePoints.isNotEmpty() && !(activeTool == PenToolType.ERASER && eraseWholeStroke)) {
            drawStroke(
                DrawingStroke(
                    id = 0L,
                    tool = activeTool,
                    colorArgb = activeColorArgb,
                    strokeWidthDp = activeStrokeWidthDp,
                    alpha = activeTool.defaultAlpha,
                    points = activePoints,
                ),
            )
        }
    }
}

private fun DrawScope.drawStroke(stroke: DrawingStroke) {
    if (stroke.points.isEmpty()) return

    val width = size.width
    val height = size.height

    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * width, first.y * height)
        if (stroke.points.size == 1) {
            lineTo(first.x * width + 0.5f, first.y * height + 0.5f)
        } else {
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]
                val curr = stroke.points[i]
                val prevX = prev.x * width
                val prevY = prev.y * height
                val currX = curr.x * width
                val currY = curr.y * height
                val midX = (prevX + currX) / 2f
                val midY = (prevY + currY) / 2f
                quadraticTo(prevX, prevY, midX, midY)
            }
            val last = stroke.points.last()
            lineTo(last.x * width, last.y * height)
        }
    }

    val avgPressure = stroke.points.map { it.pressure }.average().toFloat().coerceIn(0.6f, 1.4f)
    val strokePx = stroke.strokeWidthDp.dp.toPx() * avgPressure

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

    drawPath(
        path = path,
        color = drawColor,
        style = Stroke(
            width = strokePx,
            cap = cap,
            join = StrokeJoin.Round,
        ),
        blendMode = blendMode,
    )
}
