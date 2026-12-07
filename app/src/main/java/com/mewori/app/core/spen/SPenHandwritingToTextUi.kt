package com.mewori.app.core.spen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.StrokePoint
import kotlinx.coroutines.delay

/**
 * Floating recognition preview & candidate chip bar used when writing directly on full-page
 * canvases (DailyPage / DiaryEntry) in S-Pen-to-Text mode.
 */
@Composable
fun SPenInlineRecognitionBar(
    recognizedText: String,
    candidates: List<String>,
    onSelectCandidate: (String) -> Unit,
    onCommit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = recognizedText.ifEmpty { stringResource(R.string.spen_pad_recognizing) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (candidates.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    candidates.take(4).forEach { cand ->
                        AssistChip(
                            onClick = { onSelectCandidate(cand) },
                            label = { Text(cand, maxLines = 1) },
                        )
                    }
                }
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.spen_pad_clear),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onCommit,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = stringResource(R.string.spen_pad_commit),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Compact stylus-only handwriting recognition pad for single-line / short inputs
 * (SearchScreen and TaskEditorBottomSheet), completely independent of the system keyboard.
 */
@Composable
fun SPenCompactHandwritingPad(
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strokes = remember { mutableStateListOf<DrawingStroke>() }
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    var lastInkChangeAt by remember { mutableLongStateOf(0L) }
    var padAspect by remember { mutableFloatStateOf(2.4f) }
    var recognized by remember { mutableStateOf(MeworiInkRecognizer.RecognitionResult("")) }

    LaunchedEffect(lastInkChangeAt) {
        if (lastInkChangeAt == 0L || strokes.isEmpty()) {
            recognized = MeworiInkRecognizer.RecognitionResult("")
            return@LaunchedEffect
        }
        delay(220L)
        recognized = MeworiInkRecognizer.recognize(strokes.toList(), aspectRatio = padAspect)
        delay(780L)
        if (recognized.text.isNotEmpty()) {
            onCommitText(recognized.text)
            strokes.clear()
            recognized = MeworiInkRecognizer.RecognitionResult("")
            lastInkChangeAt = 0L
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = recognized.text.ifEmpty { stringResource(R.string.spen_pad_hint) },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (recognized.text.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (recognized.text.isNotEmpty()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onCommitText(" ") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SpaceBar,
                        contentDescription = stringResource(R.string.spen_pad_space),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            strokes.clear()
                            recognized = MeworiInkRecognizer.RecognitionResult("")
                            lastInkChangeAt = 0L
                        } else {
                            onBackspace()
                        }
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = stringResource(R.string.spen_pad_backspace),
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (recognized.text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onCommitText(recognized.text)
                            strokes.clear()
                            recognized = MeworiInkRecognizer.RecognitionResult("")
                            lastInkChangeAt = 0L
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = stringResource(R.string.spen_pad_commit),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (recognized.candidates.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    recognized.candidates.take(4).forEach { candidate ->
                        AssistChip(
                            onClick = {
                                onCommitText(candidate)
                                strokes.clear()
                                recognized = MeworiInkRecognizer.RecognitionResult("")
                                lastInkChangeAt = 0L
                            },
                            label = { Text(candidate) },
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .onSizeChanged { sz ->
                        if (sz.width > 0 && sz.height > 0) {
                            padAspect = sz.width.toFloat() / sz.height.toFloat()
                        }
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val initial = awaitPointerEvent(PointerEventPass.Initial)
                                val down = initial.changes.firstOrNull {
                                    it.pressed &&
                                        !it.previousPressed &&
                                        (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                                } ?: continue
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val collected = try {
                                    activePoints.clear()
                                    var lastX = down.position.x
                                    var lastY = down.position.y
                                    activePoints.add(
                                        StrokePoint(
                                            x = (lastX / w).coerceIn(0f, 1f),
                                            y = (lastY / h).coerceIn(0f, 1f),
                                            pressure = 1f,
                                        ),
                                    )
                                    down.consume()
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) {
                                            ch.consume()
                                            break
                                        }
                                        val dx = ch.position.x - lastX
                                        val dy = ch.position.y - lastY
                                        if (dx * dx + dy * dy >= 6.25f) {
                                            lastX = ch.position.x
                                            lastY = ch.position.y
                                            activePoints.add(
                                                StrokePoint(
                                                    x = (lastX / w).coerceIn(0f, 1f),
                                                    y = (lastY / h).coerceIn(0f, 1f),
                                                    pressure = 1f,
                                                ),
                                            )
                                        }
                                        ch.consume()
                                    }
                                    activePoints.toList()
                                } finally {
                                    activePoints.clear()
                                }
                                if (collected.isNotEmpty()) {
                                    if (down.type == PointerType.Eraser) {
                                        strokes.clear()
                                    } else {
                                        strokes.add(
                                            DrawingStroke(
                                                id = System.nanoTime(),
                                                tool = PenToolType.PEN,
                                                colorArgb = 0xFF1A237EL,
                                                strokeWidthDp = 2.6f,
                                                alpha = 1f,
                                                points = collected,
                                            ),
                                        )
                                    }
                                    lastInkChangeAt = System.currentTimeMillis()
                                }
                            }
                        }
                    },
            ) {
                val guideColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                val inkColor = MaterialTheme.colorScheme.primary
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baselineY = size.height * 0.72f
                    val midlineY = size.height * 0.34f
                    drawLine(guideColor, Offset(12f, baselineY), Offset(size.width - 12f, baselineY), strokeWidth = 1.5f)
                    drawLine(guideColor.copy(alpha = 0.3f), Offset(12f, midlineY), Offset(size.width - 12f, midlineY), strokeWidth = 1f)

                    fun drawNormalized(pts: List<StrokePoint>) {
                        if (pts.isEmpty()) return
                        val path = Path().apply {
                            moveTo(pts[0].x * size.width, pts[0].y * size.height)
                            if (pts.size == 1) {
                                lineTo(pts[0].x * size.width + 0.5f, pts[0].y * size.height + 0.5f)
                            } else {
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                }
                            }
                        }
                        drawPath(
                            path = path,
                            color = inkColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }

                    strokes.forEach { drawNormalized(it.points) }
                    if (activePoints.isNotEmpty()) {
                        drawNormalized(activePoints)
                    }
                }
            }
        }
    }
}
