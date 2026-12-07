package com.mewori.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.core.navigation.MeworiNavHost
import com.mewori.app.core.spen.LocalSPenEnabled
import com.mewori.app.core.spen.SPenHardwareEventBus
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.AppLockHelper
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.feature.dailypage.components.BlackCatCornerSticker
import com.mewori.app.feature.widget.MeworiWidgetRouter
import com.mewori.app.ui.theme.MeworiTheme
import com.mewori.app.ui.theme.MeworiThemeTokens
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesDataStore: UserPreferencesDataStore

    private var isUnlocked by mutableStateOf(false)
    private var pendingWidgetDestination by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onStop() {
        super.onStop()
        isUnlocked = false
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (SPenHardwareEventBus.onMotionEvent(ev)) {
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        SPenHardwareEventBus.onMotionEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (SPenHardwareEventBus.onKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(MeworiWidgetRouter.EXTRA_WIDGET_DESTINATION)?.let { dest ->
            pendingWidgetDestination = dest
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        pendingWidgetDestination = intent?.getStringExtra(MeworiWidgetRouter.EXTRA_WIDGET_DESTINATION)
        val cachedTheme = ThemePrefsCache.read(this)
        val initialPrefs = UserPreferences(
            themeMode = cachedTheme.themeMode,
            colorTheme = cachedTheme.colorTheme,
            paperToneMode = cachedTheme.paperToneMode,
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

            val needsLock = prefs.appLockEnabled && !isUnlocked && AppLockHelper.isDeviceSecure(this)

            LaunchedEffect(needsLock) {
                if (needsLock) {
                    AppLockHelper.authenticate(
                        context = this@MainActivity,
                        onSuccess = { isUnlocked = true },
                        onFailure = {},
                    )
                }
            }

            MeworiTheme(
                darkTheme = darkTheme,
                amoledBlack = amoledBlack,
                colorTheme = prefs.colorTheme,
                paperToneMode = prefs.paperToneMode,
            ) {
                CompositionLocalProvider(LocalSPenEnabled provides prefs.sPenSettings.enabled) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MeworiNavHost(
                            pendingWidgetDestination = pendingWidgetDestination,
                            onConsumeWidgetDestination = { pendingWidgetDestination = null },
                        )
                        if (needsLock) {
                            AppLockOverlay(
                                onUnlockClick = {
                                    AppLockHelper.authenticate(
                                        context = this@MainActivity,
                                        onSuccess = { isUnlocked = true },
                                        onFailure = {},
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockOverlay(
    onUnlockClick: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paperCream)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BlackCatCornerSticker()
            Text(
                text = stringResource(id = R.string.app_lock_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(id = R.string.app_lock_screen_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onUnlockClick,
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = colors.paperElevated,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(text = stringResource(id = R.string.app_lock_unlock_button))
            }
        }
    }
}
