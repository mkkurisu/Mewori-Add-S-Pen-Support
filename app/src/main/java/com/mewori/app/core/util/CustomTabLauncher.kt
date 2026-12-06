package com.mewori.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.ColorInt
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Launches web URLs inside Android Custom Tabs (Chrome Custom Tabs / compatible browser)
 * strictly on user click. Intentionally performs NO background service binding, warmup,
 * or speculative prefetching (mayLaunchUrl).
 */
object CustomTabLauncher {

    fun openUrl(
        context: Context,
        url: String,
        @ColorInt toolbarColor: Int,
        isDarkTheme: Boolean,
    ) {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            openExternalFallback(context, uri)
            return
        }

        val launched = runCatching {
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .setNavigationBarColor(toolbarColor)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setColorScheme(
                    if (isDarkTheme) {
                        CustomTabsIntent.COLOR_SCHEME_DARK
                    } else {
                        CustomTabsIntent.COLOR_SCHEME_LIGHT
                    },
                )
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()

            customTabsIntent.launchUrl(context, uri)
            true
        }.getOrDefault(false)

        if (!launched) {
            openExternalFallback(context, uri)
        }
    }

    private fun openExternalFallback(context: Context, uri: Uri) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
