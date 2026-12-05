package com.mewori.app.feature.dailypage.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NotebookPaperSurface(
    modifier: Modifier = Modifier,
    template: PageTemplate = PageTemplate.CREAM_LINED,
    backgroundImagePath: String? = null,
    lineSpacing: Dp = 36.dp,
    marginOffset: Dp = 38.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MeworiThemeTokens.colors

    val baseBackground = when (template) {
        PageTemplate.CREAM_LINED,
        PageTemplate.CREAM_DOTTED,
        PageTemplate.PASTEL_GRID,
        -> colors.paperCream
        PageTemplate.SAKURA_BLOSSOM -> colors.templateSakuraPaper
        PageTemplate.LAVENDER_LINED -> colors.templateLavenderPaper
    }

    val backgroundBitmap: ImageBitmap? by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = backgroundImagePath,
    ) {
        value = if (backgroundImagePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(backgroundImagePath)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBackground),
    ) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseBackground.copy(alpha = 0.48f)),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val lineSpacingPx = lineSpacing.toPx()
                    val marginX = marginOffset.toPx()
                    val strokePx = 1.dp.toPx()

                    when (template) {
                        PageTemplate.CREAM_LINED -> {
                            var y = lineSpacingPx
                            while (y < size.height) {
                                drawLine(
                                    color = colors.paperLine,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                                y += lineSpacingPx
                            }
                            drawLine(
                                color = colors.paperMarginPink,
                                start = Offset(marginX, 0f),
                                end = Offset(marginX, size.height),
                                strokeWidth = 1.4.dp.toPx(),
                            )
                        }

                        PageTemplate.CREAM_DOTTED -> {
                            val dotStep = 24.dp.toPx()
                            val dotRadius = 1.5.dp.toPx()
                            var y = dotStep
                            while (y < size.height) {
                                var x = dotStep
                                while (x < size.width) {
                                    drawCircle(
                                        color = colors.paperLine,
                                        radius = dotRadius,
                                        center = Offset(x, y),
                                    )
                                    x += dotStep
                                }
                                y += dotStep
                            }
                        }

                        PageTemplate.PASTEL_GRID -> {
                            val gridStep = 26.dp.toPx()
                            val gridColor = colors.sakuraPink.copy(alpha = 0.24f)
                            var x = gridStep
                            while (x < size.width) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = strokePx,
                                )
                                x += gridStep
                            }
                            var y = gridStep
                            while (y < size.height) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                                y += gridStep
                            }
                        }

                        PageTemplate.SAKURA_BLOSSOM -> {
                            val petalLineColor = colors.sakuraPink.copy(alpha = 0.28f)
                            var y = lineSpacingPx
                            while (y < size.height) {
                                drawLine(
                                    color = petalLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                                y += lineSpacingPx
                            }
                            val blossomCenters = listOf(
                                Offset(size.width - 42.dp.toPx(), 48.dp.toPx()) to 16.dp.toPx(),
                                Offset(size.width - 84.dp.toPx(), 78.dp.toPx()) to 10.dp.toPx(),
                                Offset(26.dp.toPx(), size.height - 96.dp.toPx()) to 14.dp.toPx(),
                            )
                            blossomCenters.forEach { (center, radius) ->
                                for (i in 0 until 5) {
                                    val angle = Math.toRadians(i * 72.0 - 90.0)
                                    val petalCenter = Offset(
                                        x = center.x + (cos(angle) * radius * 0.65).toFloat(),
                                        y = center.y + (sin(angle) * radius * 0.65).toFloat(),
                                    )
                                    drawCircle(
                                        color = colors.sakuraPink.copy(alpha = 0.34f),
                                        radius = radius * 0.48f,
                                        center = petalCenter,
                                    )
                                }
                                drawCircle(
                                    color = colors.sparkleGold.copy(alpha = 0.55f),
                                    radius = radius * 0.24f,
                                    center = center,
                                )
                            }
                        }

                        PageTemplate.LAVENDER_LINED -> {
                            val lavenderLine = colors.softLavender
                            var y = lineSpacingPx
                            while (y < size.height) {
                                drawLine(
                                    color = lavenderLine,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                                y += lineSpacingPx
                            }
                            drawLine(
                                color = colors.templateLavenderMargin,
                                start = Offset(marginX, 0f),
                                end = Offset(marginX, size.height),
                                strokeWidth = 1.4.dp.toPx(),
                            )
                        }
                    }
                },
            content = content,
        )
    }
}
