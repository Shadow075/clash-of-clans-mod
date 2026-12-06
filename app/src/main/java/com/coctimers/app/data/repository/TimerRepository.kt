package com.coctimers.app.data.repository

import android.content.Context
import com.coctimers.app.alarm.TimerAlarmScheduler
import com.coctimers.app.data.local.AppDatabase
import com.coctimers.app.data.local.ProfileEntity
import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.ImportResult
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType
import com.coctimers.app.data.parser.CocExportParser
import com.coctimers.app.widget.CocWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

class TimerRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val gameDataRepository: GameDataRepository,
    private val alarmScheduler: TimerAlarmScheduler
) {
    private val profileDao = database.profileDao()
    private val timerDao = database.upgradeTimerDao()

    private val parser = CocExportParser { dataId, fallbackCategory ->
        gameDataRepository.resolveObject(dataId, fallbackCategory)
    }

    val profilesFlow: Flow<List<ProfileEntity>> = profileDao.observeAll()
    val activeProfileFlow: Flow<ProfileEntity?> = profileDao.observeActive()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeProfileTimersFlow: Flow<List<UpgradeTimerEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList())
            else timerDao.observeByProfile(profile.tag)
        }

    suspend fun ensureDefaultProfile(): ProfileEntity {
        val current = profileDao.getActive()
        if (current != null) return current
        val defaultProfile = ProfileEntity(
            tag = "#MAIN",
            name = "Основной профиль",
            totalBuilders = 5,
            lastImportTimestampMillis = 0L,
            isActive = true
        )
        profileDao.upsert(defaultProfile)
        return defaultProfile
    }

    suspend fun switchProfile(tag: String) {
        profileDao.setActiveProfile(tag)
        CocWidgetUpdater.updateAllWidgets(context)
    }

    suspend fun importFromJson(rawJson: String): Result<ImportResult> = runCatching {
        val nowMillis = System.currentTimeMillis()
        val parsed = parser.parse(rawJson, nowMillis)

        val existing = profileDao.getByTag(parsed.profileTag)
        val buildersCount = parsed.totalBuildersDetected ?: existing?.totalBuilders ?: 5
        val profile = ProfileEntity(
            tag = parsed.profileTag,
            name = existing?.name ?: parsed.profileTag,
            totalBuilders = buildersCount,
            lastImportTimestampMillis = nowMillis,
            isActive = true
        )

        profileDao.clearActiveFlags()
        profileDao.upsert(profile)

        val oldActiveTimers = timerDao.getActiveByProfile(parsed.profileTag).filter { !it.isManual }
        oldActiveTimers.forEach { alarmScheduler.cancelTimerAlarm(it.id) }

        timerDao.deleteImportedForProfile(parsed.profileTag)
        val insertedIds = timerDao.insertAll(parsed.activeTimers)
        parsed.activeTimers.forEachIndexed { index, timer ->
            val generatedId = insertedIds.getOrNull(index) ?: return@forEachIndexed
            alarmScheduler.scheduleTimerAlarm(timer.copy(id = generatedId))
        }

        CocWidgetUpdater.updateAllWidgets(context)

        ImportResult(
            profileTag = parsed.profileTag,
            importedCount = parsed.activeTimers.size,
            skippedExpiredCount = parsed.skippedExpiredCount,
            totalBuildersDetected = parsed.totalBuildersDetected
        )
    }

    suspend fun addManualTimer(
        name: String,
        category: UpgradeCategory,
        village: VillageType,
        currentLevel: Int?,
        durationSeconds: Long
    ) {
        if (durationSeconds <= 0L) return
        val profile = ensureDefaultProfile()
        val nowMillis = System.currentTimeMillis()
        val timer = UpgradeTimerEntity(
            profileTag = profile.tag,
            dataId = null,
            name = name.trim(),
            category = category,
            village = village,
            currentLevel = currentLevel,
            targetLevel = currentLevel?.plus(1),
            startTimestampMillis = nowMillis,
            totalDurationSeconds = durationSeconds,
            endTimestampMillis = nowMillis + durationSeconds * 1000L,
            isCompleted = false,
            isManual = true
        )
        val id = timerDao.insert(timer)
        alarmScheduler.scheduleTimerAlarm(timer.copy(id = id))
        CocWidgetUpdater.updateAllWidgets(context)
    }

    suspend fun reduceTimerByMillis(timerId: Long, deltaMillis: Long) {
        val timer = timerDao.getById(timerId) ?: return
        if (timer.isCompleted) return
        val nowMillis = System.currentTimeMillis()
        val newEnd = timer.endTimestampMillis - deltaMillis
        if (newEnd <= nowMillis) {
            completeTimerNow(timerId)
        } else {
            val updated = timer.copy(endTimestampMillis = newEnd)
            timerDao.update(updated)
            alarmScheduler.scheduleTimerAlarm(updated)
            CocWidgetUpdater.updateAllWidgets(context)
        }
    }

    suspend fun applyBuilderPotionToAllBuilders(profileTag: String) {
        // Builder Potion speeds up builders 10x for 1 hour => saves 9 hours of real time
        val nineHoursMillis = 9L * 3600L * 1000L
        val activeTimers = timerDao.getActiveByProfile(profileTag)
            .filter { it.village == VillageType.HOME && (it.category == UpgradeCategory.BUILDER || it.category == UpgradeCategory.HERO) }

        val nowMillis = System.currentTimeMillis()
        for (timer in activeTimers) {
            val newEnd = timer.endTimestampMillis - nineHoursMillis
            if (newEnd <= nowMillis) {
                timerDao.markCompleted(timer.id)
                alarmScheduler.cancelTimerAlarm(timer.id)
            } else {
                val updated = timer.copy(endTimestampMillis = newEnd)
                timerDao.update(updated)
                alarmScheduler.scheduleTimerAlarm(updated)
            }
        }
        CocWidgetUpdater.updateAllWidgets(context)
    }

    suspend fun completeTimerNow(timerId: Long) {
        timerDao.markCompleted(timerId)
        alarmScheduler.cancelTimerAlarm(timerId)
        CocWidgetUpdater.updateAllWidgets(context)
    }

    suspend fun deleteTimer(timerId: Long) {
        timerDao.deleteById(timerId)
        alarmScheduler.cancelTimerAlarm(timerId)
        CocWidgetUpdater.updateAllWidgets(context)
    }

    suspend fun renameTimer(timerId: Long, newName: String, saveForDataId: Boolean) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val timer = timerDao.getById(timerId) ?: return
        if (saveForDataId && timer.dataId != null) {
            gameDataRepository.saveCustomName(timer.dataId, trimmed)
            timerDao.updateNameByDataId(timer.dataId, trimmed)
        } else {
            timerDao.updateName(timerId, trimmed)
        }
        CocWidgetUpdater.updateAllWidgets(context)
    }
}
