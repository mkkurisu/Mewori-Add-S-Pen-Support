package com.mewori.app.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.mewori.app.MainActivity
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.data.local.db.MeworiDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun database(): MeworiDatabase
    fun userPreferencesDataStore(): UserPreferencesDataStore
}

object MeworiWidgetRouter {
    const val EXTRA_WIDGET_DESTINATION = "mewori_widget_destination"
    const val DEST_TODAY = "today"
    const val DEST_UPCOMING = "upcoming"
    const val DEST_DIARY_TODAY = "diary_today"
    const val DEST_CYCLE = "cycle"

    fun entryPoint(context: Context): WidgetEntryPoint {
        return EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
    }

    fun launchPendingIntent(
        context: Context,
        destination: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun requestUpdateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val providers = listOf(
            com.tempestian.mewori.widget.MeworiWidgetProvider::class.java,
            com.tempestian.mewori.widget.MeworiPlannedWidgetProvider::class.java,
            com.tempestian.mewori.widget.MeworiDiaryMoodWidgetProvider::class.java,
            com.tempestian.mewori.widget.MeworiCycleWidgetProvider::class.java,
        )
        providers.forEach { clazz ->
            val ids = manager.getAppWidgetIds(ComponentName(appContext, clazz))
            if (ids.isNotEmpty()) {
                val intent = Intent(appContext, clazz).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }
    }
}
