package com.coctimers.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY isActive DESC, lastImportTimestampMillis DESC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE tag = :tag LIMIT 1")
    suspend fun getByTag(tag: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("UPDATE profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE profiles SET isActive = 1 WHERE tag = :tag")
    suspend fun markActive(tag: String)

    @Transaction
    suspend fun setActiveProfile(tag: String) {
        clearActiveFlags()
        markActive(tag)
    }
}

@Dao
interface UpgradeTimerDao {
    @Query("SELECT * FROM upgrade_timers WHERE profileTag = :profileTag ORDER BY isCompleted ASC, endTimestampMillis ASC")
    fun observeByProfile(profileTag: String): Flow<List<UpgradeTimerEntity>>

    @Query("SELECT * FROM upgrade_timers WHERE profileTag = :profileTag AND isCompleted = 0 ORDER BY endTimestampMillis ASC")
    suspend fun getActiveByProfile(profileTag: String): List<UpgradeTimerEntity>

    @Query("SELECT * FROM upgrade_timers WHERE isCompleted = 0 ORDER BY endTimestampMillis ASC")
    suspend fun getAllActive(): List<UpgradeTimerEntity>

    @Query("SELECT * FROM upgrade_timers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UpgradeTimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(timers: List<UpgradeTimerEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(timer: UpgradeTimerEntity): Long

    @Update
    suspend fun update(timer: UpgradeTimerEntity)

    @Query("DELETE FROM upgrade_timers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM upgrade_timers WHERE profileTag = :profileTag AND isManual = 0")
    suspend fun deleteImportedForProfile(profileTag: String)

    @Query("UPDATE upgrade_timers SET isCompleted = 1 WHERE id = :id")
    suspend fun markCompleted(id: Long)

    @Query("UPDATE upgrade_timers SET isCompleted = 1 WHERE isCompleted = 0 AND endTimestampMillis <= :nowMillis")
    suspend fun markExpiredCompleted(nowMillis: Long): Int

    @Query("UPDATE upgrade_timers SET name = :newName WHERE id = :id")
    suspend fun updateName(id: Long, newName: String)

    @Query("UPDATE upgrade_timers SET name = :newName WHERE dataId = :dataId")
    suspend fun updateNameByDataId(dataId: Int, newName: String)
}

@Dao
interface CustomNameDao {
    @Query("SELECT * FROM custom_names")
    suspend fun getAll(): List<CustomNameEntity>

    @Query("SELECT customName FROM custom_names WHERE dataId = :dataId LIMIT 1")
    suspend fun getName(dataId: Int): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(customName: CustomNameEntity)
}
