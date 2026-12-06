package com.coctimers.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey
    val tag: String,
    val name: String,
    val totalBuilders: Int = 5,
    val lastImportTimestampMillis: Long = 0L,
    val isActive: Boolean = false
)

@Entity(
    tableName = "upgrade_timers",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["tag"],
            childColumns = ["profileTag"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profileTag"]),
        Index(value = ["endTimestampMillis"])
    ]
)
data class UpgradeTimerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val profileTag: String,
    val dataId: Int? = null,
    val name: String,
    val category: UpgradeCategory,
    val village: VillageType,
    val currentLevel: Int? = null,
    val targetLevel: Int? = null,
    val startTimestampMillis: Long,
    val totalDurationSeconds: Long,
    val endTimestampMillis: Long,
    val isCompleted: Boolean = false,
    val isManual: Boolean = false
)

@Entity(tableName = "custom_names")
data class CustomNameEntity(
    @PrimaryKey
    val dataId: Int,
    val customName: String
)
