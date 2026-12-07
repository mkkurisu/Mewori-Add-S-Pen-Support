package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.core.spen.SPenHoverTooltip
import com.mewori.app.core.spen.describePenColor
import com.mewori.app.domain.model.MeworiPenPalette
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.SPenWritingMode
import com.mewori.app.feature.settings.components.ColorSpectrumDialog
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun DrawingToolbar(
    activeTool: PenToolType,
    activeColorArgb: Long,
    activeWidthDp: Float,
    eraseWholeStroke: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onSelectTool: (PenToolType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onWidthChange: (Float) -> Unit,
    onToggleEraseWholeStroke: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    paletteColors: List<Long> = MeworiPenPalette.penColors,
    onCustomizeColor: ((index: Int, colorArgb: Long) -> Unit)? = null,
    sPenEnabled: Boolean = false,
    sPenWritingMode: SPenWritingMode = SPenWritingMode.DIRECT_HANDWRITING,
    sPenPalmRejectionEnabled: Boolean = true,
    sPenPressureEnabled: Boolean = true,
    onSPenWritingModeChange: ((SPenWritingMode) -> Unit)? = null,
    onSPenPalmRejectionChange: ((Boolean) -> Unit)? = null,
    onSPenPressureChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current
    var editingColorSlotIndex by remember { mutableStateOf<Int?>(null) }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colors.sakuraSoft,
        selectedLabelColor = colors.sakuraDeep,
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colors.paperLine),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PenToolButton(
                        icon = Icons.Outlined.Create,
                        label = stringResource(id = PenToolType.PEN.labelRes),
                        selected = activeTool == PenToolType.PEN,
                        onClick = { onSelectTool(PenToolType.PEN) },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.Edit,
                        label = stringResource(id = PenToolType.PENCIL.labelRes),
                        selected = activeTool == PenToolType.PENCIL,
                        onClick = { onSelectTool(PenToolType.PENCIL) },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.BorderColor,
                        label = stringResource(id = PenToolType.HIGHLIGHTER.labelRes),
                        selected = activeTool == PenToolType.HIGHLIGHTER,
                        onClick = { onSelectTool(PenToolType.HIGHLIGHTER) },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.AutoFixHigh,
                        label = stringResource(id = PenToolType.ERASER.labelRes),
                        selected = activeTool == PenToolType.ERASER,
                        onClick = { onSelectTool(PenToolType.ERASER) },
                    )
                }

                Row {
                    SPenHoverTooltip(tooltipText = stringResource(id = R.string.cd_undo)) {
                        IconButton(onClick = onUndo, enabled = canUndo) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(id = R.string.cd_undo),
                                tint = if (canUndo) colors.inkPrimary else colors.inkMuted.copy(alpha = 0.4f),
                            )
                        }
                    }
                    SPenHoverTooltip(tooltipText = stringResource(id = R.string.cd_redo)) {
                        IconButton(onClick = onRedo, enabled = canRedo) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = stringResource(id = R.string.cd_redo),
                                tint = if (canRedo) colors.inkPrimary else colors.inkMuted.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }

            if (activeTool == PenToolType.ERASER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onToggleEraseWholeStroke(!eraseWholeStroke) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = eraseWholeStroke,
                        onCheckedChange = onToggleEraseWholeStroke,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.sakuraDeep,
                            uncheckedColor = colors.inkSecondary,
                        ),
                    )
                    Text(
                        text = stringResource(id = R.string.drawing_erase_whole_stroke),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    paletteColors.forEachIndexed { index, argb ->
                        val isSelected = activeColorArgb == argb
                        val colorTooltip = describePenColor(
                            context = context,
                            argb = argb,
                            isSelectedForCustomize = isSelected && onCustomizeColor != null,
                        )
                        SPenHoverTooltip(tooltipText = colorTooltip) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) colors.inkPrimary else colors.paperLine,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        if (isSelected && onCustomizeColor != null) {
                                            editingColorSlotIndex = index
                                        } else {
                                            onSelectColor(argb)
                                        }
                                    },
                            ) {
                                if (isSelected && onCustomizeColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.85f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val valueRange = when (activeTool) {
                PenToolType.HIGHLIGHTER -> 10f..28f
                PenToolType.ERASER -> 12f..34f
                else -> 1.5f..10f
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.drawing_thickness_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                )
                Slider(
                    value = activeWidthDp.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onWidthChange,
                    valueRange = valueRange,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.sakuraDeep,
                        activeTrackColor = colors.sakuraPink,
                    ),
                )
            }

            if (sPenEnabled) {
                HorizontalDivider(color = colors.paperLine)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = sPenWritingMode == SPenWritingMode.DIRECT_HANDWRITING,
                        onClick = { onSPenWritingModeChange?.invoke(SPenWritingMode.DIRECT_HANDWRITING) },
                        label = { Text(text = stringResource(id = R.string.spen_toolbar_handwriting)) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = sPenWritingMode == SPenWritingMode.STYLUS_TO_TEXT,
                        onClick = { onSPenWritingModeChange?.invoke(SPenWritingMode.STYLUS_TO_TEXT) },
                        label = { Text(text = stringResource(id = R.string.spen_toolbar_to_text)) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = sPenPalmRejectionEnabled,
                        onClick = { onSPenPalmRejectionChange?.invoke(!sPenPalmRejectionEnabled) },
                        label = { Text(text = stringResource(id = R.string.spen_toolbar_stylus_only)) },
                        colors = chipColors,
                    )
                    FilterChip(
                        selected = sPenPressureEnabled,
                        onClick = { onSPenPressureChange?.invoke(!sPenPressureEnabled) },
                        label = { Text(text = stringResource(id = R.string.spen_toolbar_pressure)) },
                        colors = chipColors,
                    )
                }
            }
        }
    }

    val colorSlot = editingColorSlotIndex
    if (colorSlot != null && colorSlot in paletteColors.indices) {
        ColorSpectrumDialog(
            title = stringResource(id = R.string.drawing_customize_color_title),
            initialColorArgb = paletteColors[colorSlot],
            onColorSelected = { selectedArgb ->
                onCustomizeColor?.invoke(colorSlot, selectedArgb)
                editingColorSlotIndex = null
            },
            onDismiss = { editingColorSlotIndex = null },
        )
    }
}

@Composable
private fun PenToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) colors.sakuraSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) colors.sakuraDeep else colors.inkSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.sakuraDeep else colors.inkSecondary,
        )
    }
}
