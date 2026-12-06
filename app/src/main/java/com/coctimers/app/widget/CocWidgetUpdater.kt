package com.coctimers.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.coctimers.app.MainActivity
import com.coctimers.app.R
import com.coctimers.app.data.local.AppDatabase
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType
import com.coctimers.app.util.TimeFormatters

object CocWidgetUpdater {

    private val ROW_IDS = intArrayOf(
        R.id.row_0,
        R.id.row_1,
        R.id.row_2,
        R.id.row_3,
        R.id.row_4,
        R.id.row_5
    )

    private const val TWENTY_FOUR_HOURS_MILLIS = 24L * 3600L * 1000L

    suspend fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, CocTimersWidgetProvider::class.java)
        val appWidgetIds = manager.getAppWidgetIds(componentName)
        if (appWidgetIds.isEmpty()) return

        for (widgetId in appWidgetIds) {
            val options = manager.getAppWidgetOptions(widgetId)
            updateSingleWidget(context, manager, widgetId, options)
        }
    }

    suspend fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle
    ) {
        val db = AppDatabase.getInstance(context)
        val nowMillis = System.currentTimeMillis()
        db.upgradeTimerDao().markExpiredCompleted(nowMillis)

        val activeProfile = db.profileDao().getActive()
        val timers = if (activeProfile != null) {
            db.upgradeTimerDao().getActiveByProfile(activeProfile.tag)
        } else {
            db.upgradeTimerDao().getAllActive()
        }.filter { !it.isCompleted && it.endTimestampMillis > nowMillis }

        val homeTimers = timers.filter { it.village == VillageType.HOME }
        val busyBuilders = homeTimers.count {
            it.category == UpgradeCategory.BUILDER || it.category == UpgradeCategory.HERO
        }
        val totalBuilders = activeProfile?.totalBuilders ?: 5
        val isLabBusy = homeTimers.any { it.category == UpgradeCategory.LAB }

        val views = RemoteViews(context.packageName, R.layout.widget_coc_timers)
        val profileLabel = activeProfile?.tag ?: "CoC Timers"
        views.setTextViewText(R.id.widget_title, "CoC Timers · $profileLabel")
        val labText = if (isLabBusy) "Лаба: занята" else "Лаба: свободна"
        views.setTextViewText(
            R.id.widget_summary,
            "Строители: $busyBuilders/$totalBuilders · $labText"
        )

        val maxRows = calculateMaxVisibleRows(options)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

        val refreshIntent = Intent(context, CocTimersWidgetProvider::class.java).apply {
            action = CocTimersWidgetProvider.ACTION_REFRESH_WIDGET
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

        if (timers.isEmpty()) {
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_empty, View.GONE)
        }

        val visibleTimers = timers.take(maxRows)
        for (i in ROW_IDS.indices) {
            val rowRootId = ROW_IDS[i]
            views.removeAllViews(rowRootId)

            if (i < visibleTimers.size) {
                val timer = visibleTimers[i]
                val remainingMillis = (timer.endTimestampMillis - nowMillis).coerceAtLeast(0L)
                val levelPart = if (timer.currentLevel != null && timer.targetLevel != null) {
                    " (${timer.currentLevel}→${timer.targetLevel})"
                } else ""

                val rowViews = RemoteViews(context.packageName, R.layout.widget_timer_row)
                rowViews.setTextColor(R.id.row_dot, categoryColorInt(timer.category))
                rowViews.setTextViewText(R.id.row_name, "${timer.name}$levelPart")

                if (remainingMillis < TWENTY_FOUR_HOURS_MILLIS) {
                    // Use native Chronometer countdown for <24h timers (zero battery drain)
                    val baseElapsed = SystemClock.elapsedRealtime() + remainingMillis
                    rowViews.setViewVisibility(R.id.row_time_static, View.GONE)
                    rowViews.setViewVisibility(R.id.row_chronometer, View.VISIBLE)
                    rowViews.setChronometerCountDown(R.id.row_chronometer, true)
                    rowViews.setChronometer(R.id.row_chronometer, baseElapsed, null, true)
                } else {
                    rowViews.setViewVisibility(R.id.row_chronometer, View.GONE)
                    rowViews.setViewVisibility(R.id.row_time_static, View.VISIBLE)
                    rowViews.setTextViewText(
                        R.id.row_time_static,
                        TimeFormatters.formatCompactCountdown(remainingMillis)
                    )
                }

                views.addView(rowRootId, rowViews)
                views.setViewVisibility(rowRootId, View.VISIBLE)
            } else {
                views.setViewVisibility(rowRootId, View.GONE)
            }
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    private fun calculateMaxVisibleRows(options: Bundle): Int {
        val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        return when {
            minHeightDp >= 240 -> 6
            minHeightDp >= 170 -> 5
            else -> 3
        }
    }

    private fun categoryColorInt(category: UpgradeCategory): Int = when (category) {
        UpgradeCategory.BUILDER -> Color.parseColor("#F5A623")
        UpgradeCategory.LAB -> Color.parseColor("#4DA6FF")
        UpgradeCategory.HERO -> Color.parseColor("#BB86FC")
        UpgradeCategory.PET -> Color.parseColor("#4CAF50")
        UpgradeCategory.BUILDER_BASE -> Color.parseColor("#26C6DA")
        UpgradeCategory.FORGE -> Color.parseColor("#F5A623")
    }
}
