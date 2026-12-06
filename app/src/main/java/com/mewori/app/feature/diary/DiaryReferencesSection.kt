package com.mewori.app.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DiaryReferencesSection(
    outgoingReferences: List<ResolvedDiaryReference>,
    incomingReferences: List<ResolvedDiaryReference>,
    onAddReferenceClick: () -> Unit,
    onOpenLinkedDay: (Long) -> Unit,
    onDeleteReference: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val currentLocale = Locale.getDefault()
    val dateFormatter = remember(currentLocale) {
        DateTimeFormatter.ofPattern("d MMM yyyy", currentLocale)
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperSurface,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.diary_references_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onAddReferenceClick,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.sakuraPink),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddLink,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(id = R.string.diary_references_add),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.sakuraDeep,
                    )
                }
            }

            if (outgoingReferences.isEmpty() && incomingReferences.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.diary_references_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            } else {
                if (outgoingReferences.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.diary_references_outgoing),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                    )
                    outgoingReferences.forEach { ref ->
                        DiaryReferenceCard(
                            reference = ref,
                            dateLabel = LocalDate.ofEpochDay(ref.linkedEpochDay).format(dateFormatter),
                            canDelete = true,
                            onOpen = { onOpenLinkedDay(ref.linkedEpochDay) },
                            onDelete = { onDeleteReference(ref.id) },
                        )
                    }
                }

                if (incomingReferences.isNotEmpty()) {
                    if (outgoingReferences.isNotEmpty()) {
                        HorizontalDivider(color = colors.paperLine)
                    }
                    Text(
                        text = stringResource(id = R.string.diary_references_incoming),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                    )
                    incomingReferences.forEach { ref ->
                        DiaryReferenceCard(
                            reference = ref,
                            dateLabel = LocalDate.ofEpochDay(ref.linkedEpochDay).format(dateFormatter),
                            canDelete = false,
                            onOpen = { onOpenLinkedDay(ref.linkedEpochDay) },
                            onDelete = {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryReferenceCard(
    reference: ResolvedDiaryReference,
    dateLabel: String,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val fallbackTitle = stringResource(id = R.string.diary_untitled)
    val displayTitle = reference.linkedTitle.ifBlank {
        reference.linkedSnippet.ifBlank { fallbackTitle }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.paperElevated,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.sakuraDeep,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.sakuraSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    reference.linkedMood?.let { mood ->
                        Text(
                            text = mood.emoji,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (reference.note.isNotBlank()) {
                    Text(
                        text = reference.note,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(id = R.string.action_delete),
                        tint = colors.inkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.sakuraDeep,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun DiaryReferencePickerDialog(
    linkableEntries: List<DiaryEntry>,
    alreadyLinkedEpochDays: Set<Long>,
    onConfirm: (targetEpochDay: Long, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val currentLocale = Locale.getDefault()
    val dateFormatter = remember(currentLocale) {
        DateTimeFormatter.ofPattern("d MMM yyyy, EEE", currentLocale)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedEpochDay by remember { mutableStateOf<Long?>(null) }
    var noteText by remember { mutableStateOf("") }

    val availableEntries = remember(linkableEntries, alreadyLinkedEpochDays, searchQuery, dateFormatter) {
        val needle = searchQuery.trim()
        linkableEntries.filter { entry ->
            if (entry.epochDay in alreadyLinkedEpochDays) return@filter false
            if (needle.isEmpty()) return@filter true
            val formattedDate = LocalDate.ofEpochDay(entry.epochDay).format(dateFormatter)
            entry.title.contains(needle, ignoreCase = true) ||
                entry.content.contains(needle, ignoreCase = true) ||
                formattedDate.contains(needle, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        title = {
            Text(
                text = stringResource(id = R.string.diary_references_picker_title),
                color = colors.inkPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(text = stringResource(id = R.string.diary_references_search_hint))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.sakuraDeep,
                        )
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (availableEntries.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.diary_references_no_entries),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(
                            items = availableEntries,
                            key = { it.epochDay },
                        ) { entry ->
                            val isSelected = selectedEpochDay == entry.epochDay
                            val dateLabel = LocalDate.ofEpochDay(entry.epochDay).format(dateFormatter)
                            val fallbackTitle = stringResource(id = R.string.diary_untitled)
                            val previewTitle = entry.title.ifBlank {
                                entry.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(50)
                                    ?: fallbackTitle
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.sakuraSoft else colors.paperElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) colors.sakuraDeep else colors.paperLine,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedEpochDay = entry.epochDay },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = dateLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = colors.sakuraDeep,
                                        )
                                        entry.mood?.let { mood ->
                                            Text(text = mood.emoji, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = previewTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    singleLine = false,
                    maxLines = 2,
                    label = {
                        Text(text = stringResource(id = R.string.diary_references_note_hint))
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = selectedEpochDay ?: return@Button
                    onConfirm(target, noteText)
                },
                enabled = selectedEpochDay != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = colors.paperElevated,
                ),
            ) {
                Text(text = stringResource(id = R.string.diary_references_link_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel), color = colors.inkSecondary)
            }
        },
    )
}
