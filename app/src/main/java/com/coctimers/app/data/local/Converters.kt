package com.coctimers.app.data.local

import androidx.room.TypeConverter
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType

class Converters {
    @TypeConverter
    fun fromUpgradeCategory(value: UpgradeCategory): String = value.name

    @TypeConverter
    fun toUpgradeCategory(value: String): UpgradeCategory =
        runCatching { UpgradeCategory.valueOf(value) }.getOrDefault(UpgradeCategory.BUILDER)

    @TypeConverter
    fun fromVillageType(value: VillageType): String = value.name

    @TypeConverter
    fun toVillageType(value: String): VillageType =
        runCatching { VillageType.valueOf(value) }.getOrDefault(VillageType.HOME)
}
