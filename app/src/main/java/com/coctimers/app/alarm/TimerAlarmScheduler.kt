package com.coctimers.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.coctimers.app.data.local.UpgradeTimerDao
import com.coctimers.app.data.local.UpgradeTimerEntity

class TimerAlarmScheduler(
    private val context: Context,
    private val timerDao: UpgradeTimerDao
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleTimerAlarm(timer: UpgradeTimerEntity) {
        if (timer.isCompleted || timer.id <= 0L) return
        val nowMillis = System.currentTimeMillis()
        if (timer.endTimestampMillis <= nowMillis) return

        val pendingIntent = createPendingIntent(timer.id)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timer.endTimestampMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timer.endTimestampMillis,
                pendingIntent
            )
        }
    }

    fun cancelTimerAlarm(timerId: Long) {
        if (timerId <= 0L) return
        alarmManager.cancel(createPendingIntent(timerId))
    }

    suspend fun rescheduleAllActiveAlarms() {
        val nowMillis = System.currentTimeMillis()
        timerDao.markExpiredCompleted(nowMillis)
        val activeTimers = timerDao.getAllActive()
        activeTimers.forEach { scheduleTimerAlarm(it) }
    }

    private fun createPendingIntent(timerId: Long): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = ACTION_TIMER_EXPIRED
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getBroadcast(
            context,
            timerId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TIMER_EXPIRED = "com.coctimers.app.ACTION_TIMER_EXPIRED"
        const val EXTRA_TIMER_ID = "extra_timer_id"
    }
}
