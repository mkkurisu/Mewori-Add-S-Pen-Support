package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.feature.dailypage.TaskEditorState
import com.mewori.app.ui.theme.MeworiThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorBottomSheet(
    state: TaskEditorState,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onAlarmEnabledChange: (Boolean) -> Unit,
    onAlarmTimeChange: (Int, Int) -> Unit,
    onPickSystemRingtone: () -> Unit,
    onPickDeviceAudio: () -> Unit,
    onResetSound: () -> Unit,
    onColorChange: (Long?) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return

    val colors = MeworiThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(
                    id = if (state.editingTaskId == null) {
                        R.string.task_editor_new_title
                    } else {
                        R.string.task_editor_edit_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
            )

            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = { Text(text = stringResource(id = R.string.task_editor_title_label)) },
                placeholder = { Text(text = stringResource(id = R.string.task_editor_title_hint)) },
                isError = state.titleError,
                supportingText = if (state.titleError) {
                    { Text(text = stringResource(id = R.string.task_editor_title_error)) }
                } else {
                    null
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.sakuraDeep,
                    unfocusedBorderColor = colors.paperLine,
                    focusedContainerColor = colors.paperElevated,
                    unfocusedContainerColor = colors.paperElevated,
                ),
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                label = { Text(text = stringResource(id = R.string.task_editor_notes_label)) },
                placeholder = { Text(text = stringResource(id = R.string.task_editor_notes_hint)) },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.sakuraDeep,
                    unfocusedBorderColor = colors.paperLine,
                    focusedContainerColor = colors.paperElevated,
                    unfocusedContainerColor = colors.paperElevated,
                ),
            )

            ReminderColorPickerRow(
                selectedColorArgb = state.colorArgb,
                onColorSelected = onColorChange,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = colors.paperElevated,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = colors.sakuraDeep,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.task_editor_alarm_toggle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkPrimary,
                            )
                        }
                        Switch(
                            checked = state.alarmEnabled,
                            onCheckedChange = onAlarmEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.paperElevated,
                                checkedTrackColor = colors.sakuraDeep,
                            ),
                        )
                    }

                    if (state.alarmEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = colors.sakuraSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTimePicker = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.task_editor_alarm_time_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                )
                                Text(
                                    text = "%02d:%02d".format(state.alarmHour, state.alarmMinute),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.sakuraDeep,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = state.soundTitle
                                    ?: stringResource(id = R.string.task_editor_sound_default),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.soundUri != null) {
                                TextButton(onClick = onResetSound) {
                                    Text(
                                        text = stringResource(id = R.string.task_editor_sound_reset),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkMuted,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onPickSystemRingtone,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, colors.paperLine),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = colors.sakuraDeep,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(id = R.string.task_editor_pick_ringtone),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                )
                            }

                            OutlinedButton(
                                onClick = onPickDeviceAudio,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, colors.paperLine),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LibraryMusic,
                                    contentDescription = null,
                                    tint = colors.sakuraDeep,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(id = R.string.task_editor_pick_song),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onDeleteClick != null) {
                    TextButton(onClick = onDeleteClick) {
                        Text(
                            text = stringResource(id = R.string.action_delete),
                            color = colors.alarmCoral,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.paperLine),
                ) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                    )
                }
                Button(
                    onClick = onSaveClick,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = colors.paperElevated,
                    ),
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.alarmHour,
            initialMinute = state.alarmMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.paperSurface,
            title = {
                Text(
                    text = stringResource(id = R.string.task_editor_pick_time_title),
                    color = colors.inkPrimary,
                )
            },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAlarmTimeChange(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(
                        text = stringResource(id = R.string.action_ok),
                        color = colors.sakuraDeep,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                    )
                }
            },
        )
    }
}
