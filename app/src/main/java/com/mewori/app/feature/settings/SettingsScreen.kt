package com.mewori.app.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.permission.AlarmPermissionHelper
import com.mewori.app.core.permission.BatteryOptimizationHelper
import com.mewori.app.data.local.datastore.PageTurnStyle
import com.mewori.app.ui.theme.MeworiThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var alarmStatus by remember { mutableStateOf(AlarmPermissionHelper.checkStatus(context)) }
    var isBatteryUnrestricted by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        alarmStatus = AlarmPermissionHelper.checkStatus(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                alarmStatus = AlarmPermissionHelper.checkStatus(context)
                isBatteryUnrestricted = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val oemGuidance = remember { BatteryOptimizationHelper.manufacturerGuidance() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_title),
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
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.paperSurface,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_notebook_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_page_turn_style_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = prefs.pageTurnStyle == PageTurnStyle.HORIZONTAL_FLIP,
                                onClick = {
                                    viewModel.onPageTurnStyleChange(PageTurnStyle.HORIZONTAL_FLIP)
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_page_turn_horizontal))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.sakuraDeep,
                                ),
                            )
                            FilterChip(
                                selected = prefs.pageTurnStyle == PageTurnStyle.VERTICAL_SCROLL,
                                onClick = {
                                    viewModel.onPageTurnStyleChange(PageTurnStyle.VERTICAL_SCROLL)
                                },
                                label = {
                                    Text(text = stringResource(id = R.string.settings_page_turn_vertical))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.sakuraDeep,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.paperLine)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.settings_page_turn_sound_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.settings_page_turn_sound_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                        Switch(
                            checked = prefs.pageTurnSoundEnabled,
                            onCheckedChange = viewModel::onPageTurnSoundChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.paperElevated,
                                checkedTrackColor = colors.sakuraDeep,
                            ),
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.paperSurface,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_alarm_reliability_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                    )

                    StatusSettingRow(
                        title = stringResource(id = R.string.permission_notifications_title),
                        isOk = alarmStatus.hasNotificationPermission,
                        actionLabel = stringResource(id = R.string.permission_action_allow),
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )

                    HorizontalDivider(color = colors.paperLine)

                    StatusSettingRow(
                        title = stringResource(id = R.string.permission_exact_alarm_title),
                        isOk = alarmStatus.canScheduleExactAlarms,
                        actionLabel = stringResource(id = R.string.permission_action_settings),
                        onAction = {
                            context.startActivity(AlarmPermissionHelper.exactAlarmSettingsIntent(context))
                        },
                    )

                    HorizontalDivider(color = colors.paperLine)

                    StatusSettingRow(
                        title = stringResource(id = R.string.permission_fullscreen_title),
                        isOk = alarmStatus.canUseFullScreenIntent,
                        actionLabel = stringResource(id = R.string.permission_action_settings),
                        onAction = {
                            context.startActivity(AlarmPermissionHelper.fullScreenIntentSettingsIntent(context))
                        },
                    )

                    HorizontalDivider(color = colors.paperLine)

                    StatusSettingRow(
                        title = stringResource(id = R.string.settings_battery_optimization_title),
                        isOk = isBatteryUnrestricted,
                        actionLabel = stringResource(id = R.string.permission_action_settings),
                        onAction = {
                            context.startActivity(
                                BatteryOptimizationHelper.batteryOptimizationSettingsIntent(context),
                            )
                        },
                    )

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
                            Text(
                                text = oemGuidance,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        AlarmPermissionHelper.appDetailsSettingsIntent(context),
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, colors.sakuraPink),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_open_app_info),
                                    color = colors.sakuraDeep,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.paperSurface,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.settings_week_start_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = stringResource(id = R.string.settings_week_start_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                    Switch(
                        checked = prefs.weekStartsOnMonday,
                        onCheckedChange = viewModel::onWeekStartsOnMondayChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.paperElevated,
                            checkedTrackColor = colors.sakuraDeep,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatusSettingRow(
    title: String,
    isOk: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.inkPrimary,
            )
            Text(
                text = stringResource(
                    id = if (isOk) R.string.settings_status_active else R.string.settings_status_needed,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isOk) colors.inkSecondary else colors.alarmCoral,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (isOk) colors.softMint else colors.sakuraSoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }

        if (!isOk) {
            Button(
                onClick = onAction,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = colors.paperElevated,
                ),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
