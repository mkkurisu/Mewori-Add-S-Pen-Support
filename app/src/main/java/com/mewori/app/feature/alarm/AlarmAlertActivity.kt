package com.mewori.app.feature.alarm

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.alarm.AlarmExtras
import com.mewori.app.core.alarm.AlarmReceiver
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.feature.dailypage.components.BlackCatCornerSticker
import com.mewori.app.ui.theme.MeworiTheme
import com.mewori.app.ui.theme.MeworiThemeTokens
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class AlarmAlertActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesDataStore: UserPreferencesDataStore

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_ALARM
        configureLockScreenDisplay()
        val cachedTheme = ThemePrefsCache.read(this)
        val initialPrefs = UserPreferences(
            themeMode = cachedTheme.themeMode,
            colorTheme = cachedTheme.colorTheme,
        )
        val systemDarkNow = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val initialDark = when (cachedTheme.themeMode) {
            ThemeMode.SYSTEM -> systemDarkNow
            ThemeMode.LIGHT -> false
            ThemeMode.DARK,
            ThemeMode.AMOLED,
            -> true
        }
        val initialBarStyle = if (initialDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle,
        )

        val taskId = intent.getLongExtra(AlarmExtras.EXTRA_TASK_ID, -1L)
        val historyId = intent.getLongExtra(AlarmExtras.EXTRA_HISTORY_ID, -1L)
        val title = intent.getStringExtra(AlarmExtras.EXTRA_TASK_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.app_name)
        val notes = intent.getStringExtra(AlarmExtras.EXTRA_TASK_NOTES).orEmpty()
        val epochDay = intent.getLongExtra(AlarmExtras.EXTRA_EPOCH_DAY, 0L)
        val soundUri = intent.getStringExtra(AlarmExtras.EXTRA_SOUND_URI)

        setContent {
            val prefs by userPreferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = initialPrefs)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK,
                ThemeMode.AMOLED,
                -> true
            }
            val amoledBlack = prefs.themeMode == ThemeMode.AMOLED

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            MeworiTheme(
                darkTheme = darkTheme,
                amoledBlack = amoledBlack,
                colorTheme = prefs.colorTheme,
            ) {
                AlarmAlertScreen(
                    title = title,
                    notes = notes,
                    onDismiss = {
                        dispatchAlarmAction(
                            action = AlarmExtras.ACTION_ALARM_DISMISS,
                            taskId = taskId,
                            historyId = historyId,
                            title = title,
                            notes = notes,
                            epochDay = epochDay,
                            soundUri = soundUri,
                        )
                        finish()
                    },
                    onSnooze = {
                        dispatchAlarmAction(
                            action = AlarmExtras.ACTION_ALARM_SNOOZE,
                            taskId = taskId,
                            historyId = historyId,
                            title = title,
                            notes = notes,
                            epochDay = epochDay,
                            soundUri = soundUri,
                        )
                        finish()
                    },
                )
            }
        }
    }

    private fun dispatchAlarmAction(
        action: String,
        taskId: Long,
        historyId: Long,
        title: String,
        notes: String,
        epochDay: Long,
        soundUri: String?,
    ) {
        val actionIntent = Intent(this, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmExtras.EXTRA_TASK_ID, taskId)
            putExtra(AlarmExtras.EXTRA_HISTORY_ID, historyId)
            putExtra(AlarmExtras.EXTRA_TASK_TITLE, title)
            putExtra(AlarmExtras.EXTRA_TASK_NOTES, notes)
            putExtra(AlarmExtras.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmExtras.EXTRA_SOUND_URI, soundUri)
        }
        sendBroadcast(actionIntent)
    }

    private fun configureLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmAlertScreen(
    title: String,
    notes: String,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val currentTime = remember {
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paperCream)
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.sakuraSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = currentTime,
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.sakuraDeep,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.paperSurface,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                        )
                        if (notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            BlackCatCornerSticker()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, colors.sakuraPink),
                ) {
                    Text(
                        text = stringResource(id = R.string.alarm_action_snooze),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.sakuraDeep,
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = colors.paperElevated,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.alarm_action_dismiss),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
