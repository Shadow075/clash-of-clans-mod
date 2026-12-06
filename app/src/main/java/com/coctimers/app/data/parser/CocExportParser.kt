package com.coctimers.app.data.parser

import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.GameObjectInfo
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType
import kotlinx.serialization.json.Json

data class ParsedExportData(
    val profileTag: String,
    val exportTimestampMillis: Long,
    val totalBuildersDetected: Int?,
    val activeTimers: List<UpgradeTimerEntity>,
    val skippedExpiredCount: Int
)

class CocExportParser(
    private val objectResolver: suspend (dataId: Int, fallbackCategory: UpgradeCategory) -> GameObjectInfo
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun parse(
        rawJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedExportData {
        val cleaned = rawJson.trim()
        require(cleaned.startsWith("{")) {
            "Буфер обмена не содержит JSON-экспорт Clash of Clans."
        }

        val root = json.decodeFromString<CocExportRoot>(cleaned)
        val profileTag = root.tag?.trim()?.takeIf { it.isNotEmpty() } ?: "#UNKNOWN"

        val baseTimestampMillis = normalizeTimestampMillis(root.timestamp, nowMillis)
        val detectedBuilders = detectTotalBuilders(root.buildings)

        val rawBuckets = listOf(
            Triple(root.buildings, UpgradeCategory.BUILDER, VillageType.HOME),
            Triple(root.traps, UpgradeCategory.BUILDER, VillageType.HOME),
            Triple(root.units, UpgradeCategory.LAB, VillageType.HOME),
            Triple(root.spells, UpgradeCategory.LAB, VillageType.HOME),
            Triple(root.siegeMachines, UpgradeCategory.LAB, VillageType.HOME),
            Triple(root.heroes, UpgradeCategory.HERO, VillageType.HOME),
            Triple(root.pets, UpgradeCategory.PET, VillageType.HOME),
            Triple(root.buildings2, UpgradeCategory.BUILDER_BASE, VillageType.BUILDER_BASE),
            Triple(root.traps2, UpgradeCategory.BUILDER_BASE, VillageType.BUILDER_BASE),
            Triple(root.units2, UpgradeCategory.BUILDER_BASE, VillageType.BUILDER_BASE),
            Triple(root.heroes2, UpgradeCategory.BUILDER_BASE, VillageType.BUILDER_BASE)
        )

        val timers = mutableListOf<UpgradeTimerEntity>()
        var skippedExpired = 0

        for ((items, fallbackCategory, village) in rawBuckets) {
            for (item in items) {
                val timerSeconds = item.timer ?: continue
                if (timerSeconds <= 0L || item.data <= 0) continue

                val endTimestampMillis = baseTimestampMillis + timerSeconds * 1000L
                if (endTimestampMillis <= nowMillis) {
                    skippedExpired++
                    continue
                }

                val info = objectResolver(item.data, fallbackCategory)
                val currentLevel = item.lvl
                val targetLevel = currentLevel?.plus(1)

                timers += UpgradeTimerEntity(
                    profileTag = profileTag,
                    dataId = item.data,
                    name = info.nameRu,
                    category = if (village == VillageType.BUILDER_BASE) UpgradeCategory.BUILDER_BASE else info.category,
                    village = village,
                    currentLevel = currentLevel,
                    targetLevel = targetLevel,
                    startTimestampMillis = baseTimestampMillis,
                    totalDurationSeconds = timerSeconds,
                    endTimestampMillis = endTimestampMillis,
                    isCompleted = false,
                    isManual = false
                )
            }
        }

        return ParsedExportData(
            profileTag = profileTag,
            exportTimestampMillis = baseTimestampMillis,
            totalBuildersDetected = detectedBuilders,
            activeTimers = timers.sortedBy { it.endTimestampMillis },
            skippedExpiredCount = skippedExpired
        )
    }

    private fun normalizeTimestampMillis(rawTimestamp: Long?, nowMillis: Long): Long {
        if (rawTimestamp == null || rawTimestamp <= 0L) return nowMillis
        // CoC export uses Unix seconds (~1.7e9), whereas millis are ~1.7e12
        return if (rawTimestamp < 10_000_000_000L) rawTimestamp * 1000L else rawTimestamp
    }

    private fun detectTotalBuilders(buildings: List<CocExportItem>): Int? {
        val builderHuts = buildings.firstOrNull { it.data == BUILDER_HUT_ID }?.cnt
        val hasBobHut = buildings.any { it.data == BOB_HUT_ID }
        if (builderHuts == null && !hasBobHut) return null
        val base = builderHuts ?: 0
        val extra = if (hasBobHut) 1 else 0
        return (base + extra).coerceIn(1, 6)
    }

    companion object {
        private const val BUILDER_HUT_ID = 1000015
        private const val BOB_HUT_ID = 1000065
    }
}
