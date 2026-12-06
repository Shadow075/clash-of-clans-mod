package com.coctimers.app.data.model

enum class UpgradeCategory(val titleRu: String) {
    BUILDER("Строитель"),
    LAB("Лаборатория"),
    HERO("Герой"),
    PET("Питомец"),
    BUILDER_BASE("Деревня строителя"),
    FORGE("Кузница")
}

enum class VillageType(val titleRu: String) {
    HOME("Основная"),
    BUILDER_BASE("Деревня строителя")
}

data class GameObjectInfo(
    val dataId: Int,
    val nameRu: String,
    val category: UpgradeCategory,
    val iconKey: String
)

data class ImportResult(
    val profileTag: String,
    val importedCount: Int,
    val skippedExpiredCount: Int,
    val totalBuildersDetected: Int?
)
