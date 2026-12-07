package com.mewori.app.core.spen

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.mewori.app.R
import com.mewori.app.domain.model.MeworiPenPalette
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.delay

@Composable
fun SPenHoverTooltip(
    tooltipText: String,
    enabled: Boolean = LocalSPenEnabled.current,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val density = LocalDensity.current
    val gapPx = with(density) { 6.dp.roundToPx() }
    var isHovered by remember { mutableStateOf(false) }
    var showTooltip by remember { mutableStateOf(false) }

    LaunchedEffect(isHovered, enabled, tooltipText) {
        if (enabled && isHovered && tooltipText.isNotBlank()) {
            delay(380L)
            showTooltip = true
        } else {
            showTooltip = false
        }
    }

    val hoverModifier = if (enabled) {
        Modifier.pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pointer = event.changes.firstOrNull {
                        it.type == PointerType.Stylus ||
                            it.type == PointerType.Eraser ||
                            it.type == PointerType.Mouse
                    }
                    if (pointer != null) {
                        when (event.type) {
                            PointerEventType.Enter,
                            PointerEventType.Move,
                            -> isHovered = !pointer.pressed
                            PointerEventType.Press,
                            PointerEventType.Exit,
                            -> {
                                isHovered = false
                                showTooltip = false
                            }
                        }
                    } else if (event.type == PointerEventType.Exit) {
                        isHovered = false
                        showTooltip = false
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val positionProvider = remember(gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                val clampedX = centeredX.coerceIn(8, (windowSize.width - popupContentSize.width - 8).coerceAtLeast(8))
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                val finalY = if (aboveY >= 8) aboveY else anchorBounds.bottom + gapPx
                return IntOffset(clampedX, finalY)
            }
        }
    }

    Box(modifier = modifier.then(hoverModifier)) {
        content()
        if (showTooltip) {
            Popup(
                popupPositionProvider = positionProvider,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                ),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = colors.inkPrimary,
                    border = BorderStroke(1.dp, colors.paperLine.copy(alpha = 0.35f)),
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = tooltipText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.paperElevated,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@StringRes
internal fun defaultPenColorNameRes(argb: Long): Int? {
    return when (argb and 0xFFFFFFFFL) {
        MeworiPenPalette.penColors[0] -> R.string.pen_color_cat_black
        MeworiPenPalette.penColors[1] -> R.string.pen_color_espresso
        MeworiPenPalette.penColors[2] -> R.string.pen_color_sakura_deep
        MeworiPenPalette.penColors[3] -> R.string.pen_color_pastel_pink
        MeworiPenPalette.penColors[4] -> R.string.pen_color_coral
        MeworiPenPalette.penColors[5] -> R.string.pen_color_sun_yellow
        MeworiPenPalette.penColors[6] -> R.string.pen_color_pastel_mint
        MeworiPenPalette.penColors[7] -> R.string.pen_color_pastel_lavender
        MeworiPenPalette.penColors[8] -> R.string.pen_color_pastel_sky
        else -> null
    }
}

@StringRes
internal fun classifyCustomColorFamilyRes(argb: Long): Int {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f

    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val saturation = if (max == 0f) 0f else delta / max

    if (max < 0.14f) return R.string.color_family_black
    if (saturation < 0.14f && max > 0.88f) return R.string.color_family_white
    if (saturation < 0.16f) return R.string.color_family_gray

    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    return when {
        hue < 18f -> R.string.color_family_red
        hue < 44f -> R.string.color_family_orange
        hue < 68f -> R.string.color_family_yellow
        hue < 158f -> R.string.color_family_green
        hue < 195f -> R.string.color_family_cyan
        hue < 258f -> R.string.color_family_blue
        hue < 298f -> R.string.color_family_purple
        hue < 342f -> R.string.color_family_pink
        else -> R.string.color_family_red
    }
}

fun describePenColor(
    context: Context,
    argb: Long,
    isSelectedForCustomize: Boolean = false,
): String {
    val defaultRes = defaultPenColorNameRes(argb)
    val baseName = if (defaultRes != null) {
        context.getString(defaultRes)
    } else {
        val family = context.getString(classifyCustomColorFamilyRes(argb))
        val hex = String.format("#%06X", (argb.toInt() and 0xFFFFFF))
        "$family ($hex)"
    }
    return if (isSelectedForCustomize) {
        "$baseName · ${context.getString(R.string.spen_hover_tap_customize)}"
    } else {
        baseName
    }
}
