package com.coctimers.app.data.repository

import android.content.Context
import com.coctimers.app.data.local.CustomNameDao
import com.coctimers.app.data.local.CustomNameEntity
import com.coctimers.app.data.model.GameObjectInfo
import com.coctimers.app.data.model.UpgradeCategory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GameDataEntryDto(
    val name_ru: String,
    val category: String,
    val icon_key: String = ""
)

class GameDataRepository(
    context: Context,
    private val customNameDao: CustomNameDao
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val builtInData: Map<Int, GameObjectInfo> by lazy {
        runCatching {
            val raw = context.assets.open("coc_gamedata.json").bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<Map<String, GameDataEntryDto>>(raw)
            parsed.mapNotNull { (key, dto) ->
                val id = key.toIntOrNull() ?: return@mapNotNull null
                val cat = runCatching { UpgradeCategory.valueOf(dto.category) }
                    .getOrDefault(UpgradeCategory.BUILDER)
                id to GameObjectInfo(
                    dataId = id,
                    nameRu = dto.name_ru,
                    category = cat,
                    iconKey = dto.icon_key
                )
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    suspend fun resolveObject(
        dataId: Int,
        fallbackCategory: UpgradeCategory
    ): GameObjectInfo {
        val customName = customNameDao.getName(dataId)
        val builtIn = builtInData[dataId]
        return when {
            customName != null -> GameObjectInfo(
                dataId = dataId,
                nameRu = customName,
                category = builtIn?.category ?: fallbackCategory,
                iconKey = builtIn?.iconKey.orEmpty()
            )
            builtIn != null -> builtIn
            else -> GameObjectInfo(
                dataId = dataId,
                nameRu = "Объект #$dataId",
                category = fallbackCategory,
                iconKey = ""
            )
        }
    }

    suspend fun saveCustomName(dataId: Int, customName: String) {
        customNameDao.upsert(CustomNameEntity(dataId = dataId, customName = customName.trim()))
    }
}
