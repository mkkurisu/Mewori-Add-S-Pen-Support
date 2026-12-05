package com.mewori.app.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.room.Room
import com.mewori.app.MainActivity
import com.mewori.app.R
import com.mewori.app.data.local.db.DatabaseMigrations
import com.mewori.app.data.local.db.MeworiDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MeworiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val summary = loadTodaySummary(context)
                appWidgetIds.forEach { widgetId ->
                    updateWidgetView(context, appWidgetManager, widgetId, summary)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadTodaySummary(context: Context): WidgetSummary {
        val today = LocalDate.now()
        val epochDay = today.toEpochDay()
        val dateText = today.format(DateTimeFormatter.ofPattern("d MMM, EEE", Locale.getDefault()))

        val db = Room.databaseBuilder(
            context.applicationContext,
            MeworiDatabase::class.java,
            MeworiDatabase.DATABASE_NAME,
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

        return try {
            val tasks = db.taskDao().getByEpochDay(epochDay)
            val pending = tasks.filterNot { it.isCompleted }
            val lines = if (pending.isEmpty()) {
                if (tasks.isEmpty()) {
                    context.getString(R.string.widget_no_tasks)
                } else {
                    context.getString(R.string.widget_all_done)
                }
            } else {
                pending.take(3).joinToString(separator = "\n") { "• ${it.title}" }
            }
            val countLabel = if (tasks.isEmpty()) {
                ""
            } else {
                context.getString(
                    R.string.widget_task_progress,
                    tasks.count { it.isCompleted },
                    tasks.size,
                )
            }
            WidgetSummary(
                dateLabel = dateText,
                countLabel = countLabel,
                tasksBody = lines,
            )
        } catch (_: Throwable) {
            WidgetSummary(
                dateLabel = dateText,
                countLabel = "",
                tasksBody = context.getString(R.string.widget_no_tasks),
            )
        } finally {
            db.close()
        }
    }

    private fun updateWidgetView(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        summary: WidgetSummary,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_mewori_today)
        views.setTextViewText(R.id.widget_date, summary.dateLabel)
        views.setTextViewText(R.id.widget_count, summary.countLabel)
        views.setTextViewText(R.id.widget_tasks_body, summary.tasksBody)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private data class WidgetSummary(
        val dateLabel: String,
        val countLabel: String,
        val tasksBody: String,
    )

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, MeworiWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(context, MeworiWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
