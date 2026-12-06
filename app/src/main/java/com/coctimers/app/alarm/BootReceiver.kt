package com.coctimers.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coctimers.app.data.local.AppDatabase
import com.coctimers.app.widget.CocWidgetUpdater
import com.coctimers.app.worker.WidgetRefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val scheduler = TimerAlarmScheduler(context, db.upgradeTimerDao())
                scheduler.rescheduleAllActiveAlarms()
                WidgetRefreshWorker.enqueuePeriodic(context)
                CocWidgetUpdater.updateAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
