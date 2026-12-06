package com.coctimers.app

import android.app.Application
import com.coctimers.app.alarm.NotificationHelper
import com.coctimers.app.alarm.TimerAlarmScheduler
import com.coctimers.app.data.local.AppDatabase
import com.coctimers.app.data.repository.GameDataRepository
import com.coctimers.app.data.repository.TimerRepository
import com.coctimers.app.worker.WidgetRefreshWorker

class CocTimersApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val gameDataRepository: GameDataRepository by lazy {
        GameDataRepository(this, database.customNameDao())
    }

    val alarmScheduler: TimerAlarmScheduler by lazy {
        TimerAlarmScheduler(this, database.upgradeTimerDao())
    }

    val timerRepository: TimerRepository by lazy {
        TimerRepository(
            context = this,
            database = database,
            gameDataRepository = gameDataRepository,
            alarmScheduler = alarmScheduler
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        WidgetRefreshWorker.enqueuePeriodic(this)
    }
}
