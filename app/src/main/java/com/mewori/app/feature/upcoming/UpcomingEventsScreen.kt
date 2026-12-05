package com.mewori.app.feature.upcoming

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.permission.AlarmPermissionDialog
import com.mewori.app.core.permission.AlarmPermissionHelper
import com.mewori.app.core.util.CyclePhase
import com.mewori.app.core.util.CycleStatus
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.core.media.PageTurnSoundPlayer
import com.mewori.app.feature.dailypage.SpecialDayEditorState
import com.mewori.app.feature.dailypage.components.ReminderColorPickerRow
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingEventsScreen(
    onBackClick: (() -> Unit)?,
    onOpenDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpcomingEventsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val soundPlayer = remember(context) { PageTurnSoundPlayer(context) }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onRefreshToday()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showPeriodDatePicker by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var permissionStatus by remember { mutableStateOf(AlarmPermissionHelper.checkStatus(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        permissionStatus = AlarmPermissionHelper.checkStatus(context)
        if (permissionStatus.allGranted) showPermissionDialog = false
    }

    val currentLocale = Locale.getDefault()
    val dateFormatter = remember(currentLocale) {
        DateTimeFormatter.ofPattern("d MMM yyyy, EEE", currentLocale)
    }
    val shortDateFormatter = remember(currentLocale) {
        DateTimeFormatter.ofPattern("d MMM", currentLocale)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.upcoming_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                    )
                },
                navigationIcon = {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(id = R.string.cd_back),
                                tint = colors.inkPrimary,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.paperCream,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::onOpenNewEventEditor,
                containerColor = colors.sakuraDeep,
                contentColor = colors.paperElevated,
                shape = MaterialTheme.shapes.large,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.upcoming_add_event),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.cycleTrackingEnabled) {
                item(key = "cycle_summary") {
                    CycleTrackerCard(
                        lastPeriodStartEpochDay = uiState.lastPeriodStartEpochDay,
                        cycleLengthDays = uiState.cycleLengthDays,
                        periodDurationDays = uiState.periodDurationDays,
                        cycleStatus = uiState.cycleStatus,
                        dateFormatter = dateFormatter,
                        shortDateFormatter = shortDateFormatter,
                        onLogToday = { viewModel.onSetLastPeriodStart(uiState.today.toEpochDay()) },
                        onPickDate = { showPeriodDatePicker = true },
                        onCycleLengthChange = viewModel::onSetCycleLength,
                        onPeriodDurationChange = viewModel::onSetPeriodDuration,
                    )
                }
            }

            if (uiState.timelineItems.isEmpty()) {
                item(key = "empty_upcoming") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = colors.paperSurface,
                        border = BorderStroke(1.dp, colors.paperLine),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.upcoming_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.upcoming_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.timelineItems,
                    key = { item ->
                        when (item) {
                            is UpcomingTimelineItem.PlannedEvent -> "event_${item.specialDay.id}"
                            is UpcomingTimelineItem.PredictedCycle -> "cycle_${item.window.startEpochDay}"
                        }
                    },
                ) { item ->
                    when (item) {
                        is UpcomingTimelineItem.PlannedEvent -> {
                            val event = item.specialDay
                            val daysLeft = event.daysRemainingFrom(uiState.today)
                            val badge = when {
                                daysLeft == 0L -> stringResource(id = R.string.special_day_today)
                                daysLeft == 1L -> stringResource(id = R.string.special_day_tomorrow)
                                else -> stringResource(id = R.string.special_day_days_left, daysLeft)
                            }
                            val nextDateLabel = LocalDate.ofEpochDay(item.sortEpochDay).format(dateFormatter)
                            val repeatText = if (event.repeatRule != SpecialDayRepeat.NONE) {
                                " • " + stringResource(id = event.repeatRule.labelRes)
                            } else {
                                ""
                            }

                            val customAccent = event.colorArgb?.let { Color(it) }
                            val badgeFg = customAccent ?: colors.sakuraDeep
                            val badgeBg = customAccent?.copy(alpha = 0.16f) ?: colors.sakuraSoft

                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = colors.paperSurface,
                                border = BorderStroke(
                                    1.dp,
                                    customAccent?.copy(alpha = 0.55f) ?: colors.paperLine,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.onOpenEditEventEditor(event) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (customAccent != null) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(customAccent),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = customAccent ?: colors.sparkleGold,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.inkPrimary,
                                        )
                                        Text(
                                            text = "$nextDateLabel • ${event.categoryLabel}$repeatText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                        )
                                    }
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeFg,
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.extraSmall)
                                            .background(badgeBg)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                    IconButton(
                                        onClick = { viewModel.onDeleteEvent(event.id) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(id = R.string.action_delete),
                                            tint = colors.inkMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        is UpcomingTimelineItem.PredictedCycle -> {
                            val window = item.window
                            val daysLeft = window.daysRemainingFrom(uiState.today).coerceAtLeast(0L)
                            val badge = when (daysLeft) {
                                0L -> stringResource(id = R.string.special_day_today)
                                1L -> stringResource(id = R.string.special_day_tomorrow)
                                else -> stringResource(id = R.string.special_day_days_left, daysLeft)
                            }
                            val startLabel = LocalDate.ofEpochDay(window.startEpochDay).format(dateFormatter)

                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = colors.sakuraSoft.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, colors.alarmCoral.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDayClick(window.startEpochDay) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        tint = colors.alarmCoral,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(id = R.string.cycle_predicted_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.inkPrimary,
                                        )
                                        Text(
                                            text = startLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkSecondary,
                                        )
                                    }
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.alarmCoral,
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.extraSmall)
                                            .background(colors.paperElevated)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPeriodDatePicker) {
        val initialMillis = (uiState.lastPeriodStartEpochDay ?: uiState.today.toEpochDay()) * 86_400_000L
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPeriodDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            viewModel.onSetLastPeriodStart(picked)
                        }
                        showPeriodDatePicker = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPeriodDatePicker = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    PlannedEventEditorDialog(
        state = uiState.editorState,
        epochDay = uiState.editorEpochDay,
        dateFormatter = dateFormatter,
        onEpochDayChange = viewModel::onEditorEpochDayChange,
        onTitleChange = viewModel::onEditorTitleChange,
        onCategoryChange = viewModel::onEditorCategoryChange,
        onRepeatChange = viewModel::onEditorRepeatChange,
        onRemindMeChange = { enabled ->
            viewModel.onEditorRemindMeChange(enabled)
            if (enabled) {
                val status = AlarmPermissionHelper.checkStatus(context)
                permissionStatus = status
                if (!status.allGranted) showPermissionDialog = true
            }
        },
        onDaysBeforeChange = viewModel::onEditorDaysBeforeChange,
        onRemindTimeChange = viewModel::onEditorRemindTimeChange,
        onColorChange = viewModel::onEditorColorChange,
        onSave = {
            if (uiState.pageTurnSoundEnabled && uiState.editorState.title.isNotBlank()) {
                soundPlayer.playCheckComplete()
            }
            viewModel.onSaveEvent()
        },
        onDismiss = viewModel::onDismissEditor,
    )

    if (showPermissionDialog) {
        AlarmPermissionDialog(
            status = permissionStatus,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenExactAlarmSettings = {
                context.startActivity(AlarmPermissionHelper.exactAlarmSettingsIntent(context))
            },
            onOpenFullScreenSettings = {
                context.startActivity(AlarmPermissionHelper.fullScreenIntentSettingsIntent(context))
            },
            onDismiss = {
                permissionStatus = AlarmPermissionHelper.checkStatus(context)
                showPermissionDialog = false
            },
        )
    }
}

@Composable
private fun CycleTrackerCard(
    lastPeriodStartEpochDay: Long?,
    cycleLengthDays: Int,
    periodDurationDays: Int,
    cycleStatus: CycleStatus?,
    dateFormatter: DateTimeFormatter,
    shortDateFormatter: DateTimeFormatter,
    onLogToday: () -> Unit,
    onPickDate: () -> Unit,
    onCycleLengthChange: (Int) -> Unit,
    onPeriodDurationChange: (Int) -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val lastDateLabel = lastPeriodStartEpochDay?.let {
        LocalDate.ofEpochDay(it).format(dateFormatter)
    } ?: stringResource(id = R.string.cycle_not_set)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperSurface,
        border = BorderStroke(1.dp, colors.alarmCoral.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = colors.alarmCoral,
                    )
                    Text(
                        text = stringResource(id = R.string.cycle_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                    )
                }

                if (cycleStatus != null) {
                    val phaseLabel = when (cycleStatus.phase) {
                        CyclePhase.MENSTRUAL -> stringResource(id = R.string.cycle_phase_menstrual)
                        CyclePhase.FOLLICULAR -> stringResource(id = R.string.cycle_phase_follicular)
                        CyclePhase.FERTILE -> stringResource(id = R.string.cycle_phase_fertile)
                        CyclePhase.LUTEAL -> stringResource(id = R.string.cycle_phase_luteal)
                        CyclePhase.LATE -> stringResource(id = R.string.cycle_phase_late)
                    }
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.alarmCoral,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.sakuraSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            if (cycleStatus != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            val headline = when {
                                cycleStatus.lateDays > 0L -> stringResource(
                                    id = R.string.cycle_late_days_headline,
                                    cycleStatus.lateDays,
                                )
                                cycleStatus.daysUntilNextPeriod == 0L -> stringResource(
                                    id = R.string.cycle_expected_today_headline,
                                )
                                else -> stringResource(
                                    id = R.string.cycle_days_until_next_headline,
                                    cycleStatus.daysUntilNextPeriod,
                                )
                            }
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.cycle_day_progress_short,
                                    cycleStatus.cycleDay,
                                    cycleStatus.cycleLengthDays,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.sakuraDeep,
                            )
                        }

                        LinearProgressIndicator(
                            progress = { cycleStatus.progressFraction },
                            color = colors.alarmCoral,
                            trackColor = colors.sakuraSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )

                        val ovulationLabel = LocalDate.ofEpochDay(cycleStatus.estimatedOvulationEpochDay)
                            .format(shortDateFormatter)
                        Text(
                            text = stringResource(id = R.string.cycle_ovulation_estimate, ovulationLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }

            Text(
                text = stringResource(id = R.string.cycle_last_start_label, lastDateLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onLogToday,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.alarmCoral,
                        contentColor = colors.paperElevated,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.cycle_started_today),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                OutlinedButton(
                    onClick = onPickDate,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, colors.sakuraPink),
                ) {
                    Text(
                        text = stringResource(id = R.string.cycle_pick_date),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.sakuraDeep,
                    )
                }
            }

            HorizontalDivider(color = colors.paperLine)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.cycle_length_label, cycleLengthDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onCycleLengthChange(cycleLengthDays - 1) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { onCycleLengthChange(cycleLengthDays + 1) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.cycle_duration_label, periodDurationDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onPeriodDurationChange(periodDurationDays - 1) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { onPeriodDurationChange(periodDurationDays + 1) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(id = R.string.cycle_estimate_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlannedEventEditorDialog(
    state: SpecialDayEditorState,
    epochDay: Long,
    dateFormatter: DateTimeFormatter,
    onEpochDayChange: (Long) -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRepeatChange: (SpecialDayRepeat) -> Unit,
    onRemindMeChange: (Boolean) -> Unit,
    onDaysBeforeChange: (Int) -> Unit,
    onRemindTimeChange: (Int, Int) -> Unit,
    onColorChange: (Long?) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return

    val colors = MeworiThemeTokens.colors
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val dayOptions = listOf(0, 1, 3, 5, 7)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = stringResource(id = R.string.upcoming_add_event),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.sakuraPink),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = LocalDate.ofEpochDay(epochDay).format(dateFormatter),
                        color = colors.inkPrimary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = { Text(text = stringResource(id = R.string.special_day_title_label)) },
                    placeholder = { Text(text = stringResource(id = R.string.special_day_title_hint)) },
                    isError = state.titleError,
                    supportingText = if (state.titleError) {
                        { Text(text = stringResource(id = R.string.special_day_title_error)) }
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
                    value = state.categoryLabel,
                    onValueChange = onCategoryChange,
                    label = { Text(text = stringResource(id = R.string.special_day_category_label)) },
                    placeholder = { Text(text = stringResource(id = R.string.special_day_category_hint)) },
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

                ReminderColorPickerRow(
                    selectedColorArgb = state.colorArgb,
                    onColorSelected = onColorChange,
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.special_day_repeat_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SpecialDayRepeat.entries.forEach { repeat ->
                            FilterChip(
                                selected = state.repeatRule == repeat,
                                onClick = { onRepeatChange(repeat) },
                                label = { Text(text = stringResource(id = repeat.labelRes)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.sakuraDeep,
                                ),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.special_day_remind_me_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Switch(
                        checked = state.remindMe,
                        onCheckedChange = onRemindMeChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.paperElevated,
                            checkedTrackColor = colors.sakuraDeep,
                        ),
                    )
                }

                if (state.remindMe) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        dayOptions.forEach { days ->
                            val label = if (days == 0) {
                                stringResource(id = R.string.special_day_same_day_only)
                            } else {
                                stringResource(id = R.string.special_day_days_option, days)
                            }
                            FilterChip(
                                selected = state.remindDaysBefore == days,
                                onClick = { onDaysBeforeChange(days) },
                                label = { Text(text = label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.sakuraDeep,
                                ),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, colors.sakuraPink),
                    ) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "%02d:%02d",
                                state.remindHour,
                                state.remindMinute,
                            ),
                            color = colors.sakuraDeep,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = colors.paperElevated,
                ),
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel), color = colors.inkSecondary)
            }
        },
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                            onEpochDayChange(picked)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.remindHour,
            initialMinute = state.remindMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.paperSurface,
            title = { Text(text = stringResource(id = R.string.task_editor_pick_time_title)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemindTimeChange(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}
