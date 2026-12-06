package com.mewori.app.core.util

import android.content.Context
import com.mewori.app.data.local.datastore.AppColorTheme
import com.mewori.app.data.local.datastore.ThemeMode

data class CachedThemePrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorTheme: AppColorTheme = AppColorTheme.SAKURA,
)

object ThemePrefsCache {

    private const val PREFS_NAME = "mewori_theme_cache"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_COLOR_THEME = "color_theme"

    fun read(context: Context): CachedThemePrefs {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = sp.getString(KEY_THEME_MODE, null)?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val palette = AppColorTheme.fromName(sp.getString(KEY_COLOR_THEME, null))
            ?: AppColorTheme.SAKURA
        return CachedThemePrefs(themeMode = mode, colorTheme = palette)
    }

    fun saveThemeMode(context: Context, mode: ThemeMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun saveColorTheme(context: Context, colorTheme: AppColorTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COLOR_THEME, colorTheme.name)
            .apply()
    }

    fun save(context: Context, mode: ThemeMode, colorTheme: AppColorTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putString(KEY_COLOR_THEME, colorTheme.name)
            .apply()
    }

    fun clear(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
