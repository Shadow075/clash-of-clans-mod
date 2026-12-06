package com.coctimers.app

import com.coctimers.app.data.model.GameObjectInfo
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType
import com.coctimers.app.data.parser.CocExportParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CocExportParserTest {

    private val dictionary = mapOf(
        1000021 to GameObjectInfo(1000021, "Арбалет", UpgradeCategory.BUILDER, "x_bow"),
        4000008 to GameObjectInfo(4000008, "Дракон", UpgradeCategory.LAB, "dragon"),
        28000001 to GameObjectInfo(28000001, "Королева лучниц", UpgradeCategory.HERO, "archer_queen"),
        1000048 to GameObjectInfo(1000048, "Громило", UpgradeCategory.BUILDER_BASE, "crusher")
    )

    private val parser = CocExportParser { dataId, fallbackCategory ->
        dictionary[dataId] ?: GameObjectInfo(
            dataId = dataId,
            nameRu = "Объект #$dataId",
            category = fallbackCategory,
            iconKey = ""
        )
    }

    @Test
    fun `parses active timers, compensates timestamp delay, detects builders and skips expired`() = runBlocking {
        val nowMillis = 1_700_003_600_000L // +1 hour after export
        val exportTimestampSec = 1_700_000_000L

        val sampleJson = """
            {
              "tag": "#2PP99L0V",
              "timestamp": $exportTimestampSec,
              "buildings": [
                { "data": 1000015, "lvl": 1, "cnt": 5 },
                { "data": 1000065, "lvl": 1 },
                { "data": 1000021, "lvl": 7, "timer": 7200 },
                { "data": 1000099, "lvl": 2, "timer": 1800 }
              ],
              "units": [
                { "data": 4000008, "lvl": 9, "timer": 10800 }
              ],
              "heroes": [
                { "data": 28000001, "lvl": 80, "timer": 86400 }
              ],
              "buildings2": [
                { "data": 1000048, "lvl": 8, "timer": 14400 }
              ]
            }
        """.trimIndent()

        val result = parser.parse(sampleJson, nowMillis = nowMillis)

        assertEquals("#2PP99L0V", result.profileTag)
        assertEquals(6, result.totalBuildersDetected)
        // 1000099 had timer=1800s (30m), which expired before nowMillis (+1h)
        assertEquals(1, result.skippedExpiredCount)
        assertEquals(4, result.activeTimers.size)

        val xbow = result.activeTimers.first { it.dataId == 1000021 }
        assertEquals("Арбалет", xbow.name)
        assertEquals(7, xbow.currentLevel)
        assertEquals(8, xbow.targetLevel)
        assertEquals(exportTimestampSec * 1000L + 7200_000L, xbow.endTimestampMillis)

        val crusher = result.activeTimers.first { it.dataId == 1000048 }
        assertEquals(VillageType.BUILDER_BASE, crusher.village)
        assertEquals(UpgradeCategory.BUILDER_BASE, crusher.category)
    }

    @Test
    fun `unknown data id falls back to Объект #id without crashing`() = runBlocking {
        val nowMillis = 1_700_000_000_000L
        val sampleJson = """
            {
              "tag": "#TEST",
              "buildings": [
                { "data": 1099999, "lvl": 3, "timer": 5000 }
              ]
            }
        """.trimIndent()

        val result = parser.parse(sampleJson, nowMillis = nowMillis)

        assertEquals(1, result.activeTimers.size)
        val item = result.activeTimers.first()
        assertEquals("Объект #1099999", item.name)
        assertTrue(item.endTimestampMillis == nowMillis + 5000_000L)
    }
}
