package com.mewori.app.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.mewori.app.R
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class MeworiPlannedWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val items = loadUpcomingEvents(context)
                appWidgetIds.forEach { widgetId ->
                    updateWidgetView(context, appWidgetManager, widgetId, items)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadUpcomingEvents(context: Context): List<PlannedWidgetItem> {
        val today = LocalDate.now()
        return try {
            val db = MeworiWidgetRouter.entryPoint(context).database()
            val entities = db.specialDayDao().getAll()
            entities
                .map { entity ->
                    SpecialDay(
                        id = entity.id,
                        epochDay = entity.epochDay,
                        title = entity.title,
                        categoryLabel = entity.category,
                        repeatRule = runCatching { SpecialDayRepeat.valueOf(entity.repeatRule) }
                            .getOrDefault(SpecialDayRepeat.NONE),
                        repeatDaysMask = entity.repeatDaysMask,
                        remindMe = entity.remindMe,
                        remindDaysBefore = entity.remindDaysBefore,
                        remindHour = entity.remindHour,
                        remindMinute = entity.remindMinute,
                        colorArgb = entity.colorArgb,
                        createdAtMillis = entity.createdAtMillis,
                    )
                }
                .mapNotNull { day ->
                    val nextDate = day.nextOccurrenceOnOrAfter(today) ?: return@mapNotNull null
                    val daysLeft = nextDate.toEpochDay() - today.toEpochDay()
                    val badge = when (daysLeft) {
                        0L -> context.getString(R.string.special_day_today)
                        1L -> context.getString(R.string.special_day_tomorrow)
                        else -> context.getString(R.string.special_day_days_left, daysLeft)
                    }
                    PlannedWidgetItem(
                        title = day.title,
                        badge = badge,
                        customColorInt = day.colorArgb?.toInt(),
                        sortEpochDay = nextDate.toEpochDay(),
                    )
                }
                .sortedBy { it.sortEpochDay }
                .take(4)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun updateWidgetView(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        items: List<PlannedWidgetItem>,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_mewori_planned)
        val palette = WidgetThemeHelper.resolve(context)
        WidgetThemeHelper.applyCardChrome(views, palette)
        WidgetThemeHelper.applyPill(views, R.id.widget_planned_count_bg, R.id.widget_planned_count, palette)
        views.setTextColor(R.id.widget_planned_header, palette.accent)
        views.setTextColor(R.id.widget_planned_empty, palette.inkSecondary)

        views.setTextViewText(R.id.widget_planned_count, items.size.toString())

        val rowIds = listOf(
            Triple(R.id.widget_planned_row_1, R.id.widget_planned_dot_1, R.id.widget_planned_title_1 to R.id.widget_planned_badge_1),
            Triple(R.id.widget_planned_row_2, R.id.widget_planned_dot_2, R.id.widget_planned_title_2 to R.id.widget_planned_badge_2),
            Triple(R.id.widget_planned_row_3, R.id.widget_planned_dot_3, R.id.widget_planned_title_3 to R.id.widget_planned_badge_3),
            Triple(R.id.widget_planned_row_4, R.id.widget_planned_dot_4, R.id.widget_planned_title_4 to R.id.widget_planned_badge_4),
        )

        if (items.isEmpty()) {
            views.setViewVisibility(R.id.widget_planned_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_planned_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_planned_empty, View.GONE)
            views.setViewVisibility(R.id.widget_planned_list, View.VISIBLE)
            rowIds.forEachIndexed { index, (rowId, dotId, textPair) ->
                val item = items.getOrNull(index)
                if (item != null) {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextColor(dotId, item.customColorInt ?: palette.accent)
                    views.setTextColor(textPair.first, palette.inkPrimary)
                    views.setTextColor(textPair.second, palette.inkSecondary)
                    views.setTextViewText(textPair.first, item.title)
                    views.setTextViewText(textPair.second, item.badge)
                } else {
                    views.setViewVisibility(rowId, View.GONE)
                }
            }
        }

        views.setOnClickPendingIntent(
            R.id.widget_planned_root,
            MeworiWidgetRouter.launchPendingIntent(context, MeworiWidgetRouter.DEST_UPCOMING, 101),
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private data class PlannedWidgetItem(
        val title: String,
        val badge: String,
        val customColorInt: Int?,
        val sortEpochDay: Long,
    )
}
