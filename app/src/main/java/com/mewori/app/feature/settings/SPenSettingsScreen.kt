package com.mewori.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.spen.SPenHardwareEventBus
import com.mewori.app.core.spen.SPenHoverTooltip
import com.mewori.app.core.spen.describePenColor
import com.mewori.app.core.spen.rememberSPenButtonGestureDetector
import com.mewori.app.domain.model.SPenHoldAction
import com.mewori.app.domain.model.SPenPressAction
import com.mewori.app.domain.model.SPenWritingMode
import com.mewori.app.feature.settings.components.ColorSpectrumDialog
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SPenSettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SPenSettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val sPen = prefs.sPenSettings
    val telemetry by SPenHardwareEventBus.telemetry.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current

    var editingColorIndex by remember { mutableStateOf<Int?>(null) }
    var lastDetectedGesture by remember { mutableStateOf("-") }

    rememberSPenButtonGestureDetector(
        enabled = sPen.enabled,
        onHoldStart = { lastDetectedGesture = "HOLD_START" },
        onHoldEnd = { lastDetectedGesture = "HOLD_END" },
        onSinglePress = { lastDetectedGesture = "SINGLE_PRESS" },
        onDoublePress = { lastDetectedGesture = "DOUBLE_PRESS" },
    )

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colors.sakuraSoft,
        selectedLabelColor = colors.sakuraDeep,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.spen_settings_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = colors.inkPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.paperCream,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSectionCard(title = stringResource(id = R.string.spen_section_general)) {
                ToggleSettingRow(
                    title = stringResource(id = R.string.spen_master_toggle_title),
                    description = stringResource(id = R.string.spen_master_toggle_desc),
                    checked = sPen.enabled,
                    onCheckedChange = viewModel::onEnabledChange,
                )
            }

            if (sPen.enabled) {
                SettingsSectionCard(title = stringResource(id = R.string.spen_section_writing)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.spen_default_writing_mode_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = stringResource(id = R.string.spen_default_writing_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SPenWritingMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = sPen.defaultWritingMode == mode,
                                    onClick = { viewModel.onDefaultWritingModeChange(mode) },
                                    label = { Text(text = stringResource(id = mode.labelRes)) },
                                    colors = chipColors,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.paperLine)

                    ToggleSettingRow(
                        title = stringResource(id = R.string.spen_palm_rejection_title),
                        description = stringResource(id = R.string.spen_palm_rejection_desc),
                        checked = sPen.palmRejectionEnabled,
                        onCheckedChange = viewModel::onPalmRejectionChange,
                    )

                    HorizontalDivider(color = colors.paperLine)

                    ToggleSettingRow(
                        title = stringResource(id = R.string.spen_pressure_title),
                        description = stringResource(id = R.string.spen_pressure_desc),
                        checked = sPen.pressureSensitivityEnabled,
                        onCheckedChange = viewModel::onPressureSensitivityEnabledChange,
                    )

                    if (sPen.pressureSensitivityEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.spen_pressure_level_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                )
                                Text(
                                    text = "${(sPen.pressureSensitivity * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.sakuraDeep,
                                )
                            }
                            Slider(
                                value = sPen.pressureSensitivity,
                                onValueChange = viewModel::onPressureSensitivityChange,
                                valueRange = 0.5f..1.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.sakuraDeep,
                                    activeTrackColor = colors.sakuraPink,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.paperLine)

                    ToggleSettingRow(
                        title = stringResource(id = R.string.spen_hover_preview_title),
                        description = stringResource(id = R.string.spen_hover_preview_desc),
                        checked = sPen.hoverPreviewEnabled,
                        onCheckedChange = viewModel::onHoverPreviewChange,
                    )
                }

                SettingsSectionCard(title = stringResource(id = R.string.spen_section_button)) {
                    Text(
                        text = stringResource(id = R.string.spen_button_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )

                    HorizontalDivider(color = colors.paperLine)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.spen_hold_action_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SPenHoldAction.entries.forEach { action ->
                                FilterChip(
                                    selected = sPen.holdAction == action,
                                    onClick = { viewModel.onHoldActionChange(action) },
                                    label = { Text(text = stringResource(id = action.labelRes)) },
                                    colors = chipColors,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.paperLine)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.spen_single_press_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SPenPressAction.entries.forEach { action ->
                                FilterChip(
                                    selected = sPen.singlePressAction == action,
                                    onClick = { viewModel.onSinglePressActionChange(action) },
                                    label = { Text(text = stringResource(id = action.labelRes)) },
                                    colors = chipColors,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.paperLine)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.spen_double_press_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SPenPressAction.entries.forEach { action ->
                                FilterChip(
                                    selected = sPen.doublePressAction == action,
                                    onClick = { viewModel.onDoublePressActionChange(action) },
                                    label = { Text(text = stringResource(id = action.labelRes)) },
                                    colors = chipColors,
                                )
                            }
                        }
                    }
                }

                SettingsSectionCard(title = stringResource(id = R.string.spen_section_palette)) {
                    Text(
                        text = stringResource(id = R.string.spen_palette_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        sPen.customPenColors.forEachIndexed { index, argb ->
                            SPenHoverTooltip(
                                tooltipText = describePenColor(
                                    context = context,
                                    argb = argb,
                                    isSelectedForCustomize = true,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(1.5.dp, colors.inkPrimary.copy(alpha = 0.55f), CircleShape)
                                        .clickable { editingColorIndex = index },
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = viewModel::onResetPenColors) {
                            Text(
                                text = stringResource(id = R.string.spen_palette_reset),
                                color = colors.sakuraDeep,
                            )
                        }
                    }
                }

                SettingsSectionCard(title = stringResource(id = R.string.spen_section_diagnostic)) {
                    Text(
                        text = stringResource(id = R.string.spen_diagnostic_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    val gestureText = when (lastDetectedGesture) {
                        "HOLD_START" -> stringResource(id = R.string.spen_diag_gesture_hold_active)
                        "HOLD_END" -> stringResource(id = R.string.spen_diag_gesture_hold_end)
                        "SINGLE_PRESS" -> stringResource(id = R.string.spen_diag_gesture_single)
                        "DOUBLE_PRESS" -> stringResource(id = R.string.spen_diag_gesture_double)
                        else -> "-"
                    }
                    Text(
                        text = stringResource(
                            id = R.string.spen_diagnostic_status_line,
                            if (telemetry.stylusTouching) {
                                stringResource(id = R.string.spen_diag_touching)
                            } else if (telemetry.stylusNear) {
                                stringResource(id = R.string.spen_diag_hovering)
                            } else {
                                stringResource(id = R.string.spen_diag_away)
                            },
                            if (telemetry.buttonPressed) {
                                stringResource(id = R.string.spen_diag_pressed)
                            } else {
                                stringResource(id = R.string.spen_diag_released)
                            },
                            (telemetry.pressure * 100f).roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.spen_diagnostic_last_gesture, gestureText),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.sakuraDeep,
                    )
                    Text(
                        text = telemetry.lastRawEvent,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                    )
                }
            }
        }
    }

    val colorIdx = editingColorIndex
    if (colorIdx != null && colorIdx in sPen.customPenColors.indices) {
        ColorSpectrumDialog(
            title = stringResource(id = R.string.drawing_customize_color_title),
            initialColorArgb = sPen.customPenColors[colorIdx],
            onColorSelected = { selectedArgb ->
                viewModel.onCustomizePenColor(colorIdx, selectedArgb)
                editingColorIndex = null
            },
            onDismiss = { editingColorIndex = null },
        )
    }
}
