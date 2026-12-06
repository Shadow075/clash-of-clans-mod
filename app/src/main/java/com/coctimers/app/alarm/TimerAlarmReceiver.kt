package com.coctimers.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coctimers.app.data.local.AppDatabase
import com.coctimers.app.widget.CocWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val timerId = intent.getLongExtra(TimerAlarmScheduler.EXTRA_TIMER_ID, -1L)
        if (timerId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val timerDao = db.upgradeTimerDao()
                val timer = timerDao.getById(timerId)
                if (timer != null && !timer.isCompleted) {
                    timerDao.markCompleted(timerId)
                    NotificationHelper.showTimerCompleted(context, timer)
                }
                CocWidgetUpdater.updateAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
