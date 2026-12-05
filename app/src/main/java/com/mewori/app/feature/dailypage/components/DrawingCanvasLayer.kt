package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
    onStrokeCompleted: (DrawingStroke) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePoints = remember { mutableStateListOf<StrokePoint>() }

    val currentTool by rememberUpdatedState(activeTool)
    val currentColor by rememberUpdatedState(activeColorArgb)
    val currentWidth by rememberUpdatedState(activeStrokeWidthDp)
    val currentOnComplete by rememberUpdatedState(onStrokeCompleted)

    val gestureModifier = if (isInteractive) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val canvasW = size.width.toFloat().coerceAtLeast(1f)
                val canvasH = size.height.toFloat().coerceAtLeast(1f)

                val downPressure = if (down.type == PointerType.Stylus) {
                    down.pressure.coerceIn(0.4f, 1.5f)
                } else {
                    1f
                }

                activePoints.clear()
                activePoints.add(
                    StrokePoint(
                        x = (down.position.x / canvasW).coerceIn(0f, 1f),
                        y = (down.position.y / canvasH).coerceIn(0f, 1f),
                        pressure = downPressure,
                    ),
                )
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
                    activePoints.add(
                        StrokePoint(
                            x = (change.position.x / canvasW).coerceIn(0f, 1f),
                            y = (change.position.y / canvasH).coerceIn(0f, 1f),
                            pressure = pressure,
                        ),
                    )
                    change.consume()
                }

                if (activePoints.isNotEmpty()) {
                    val tool = currentTool
                    val completed = DrawingStroke(
                        id = System.nanoTime(),
                        tool = tool,
                        colorArgb = currentColor,
                        strokeWidthDp = currentWidth,
                        alpha = tool.defaultAlpha,
                        points = activePoints.toList(),
                    )
                    activePoints.clear()
                    currentOnComplete(completed)
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .then(gestureModifier),
    ) {
        strokes.forEach { stroke ->
            drawStroke(stroke)
        }

        if (activePoints.isNotEmpty()) {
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
