package com.kidslaunch.launcher.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kidslaunch.launcher.data.local.entity.WhitelistedAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WhitelistedAppDao {

    @Query("SELECT * FROM whitelisted_apps ORDER BY appName COLLATE NOCASE")
    fun observeAll(): Flow<List<WhitelistedAppEntity>>

    /** App yang boleh dibuka anak saat ini. */
    @Query("SELECT * FROM whitelisted_apps WHERE isEnabled = 1 ORDER BY appName COLLATE NOCASE")
    fun observeEnabled(): Flow<List<WhitelistedAppEntity>>

    @Query("SELECT * FROM whitelisted_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun findByPackage(packageName: String): WhitelistedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<WhitelistedAppEntity>)

    @Query("DELETE FROM whitelisted_apps")
    suspend fun clear()

    /** Ganti seluruh isi tabel dengan snapshot terbaru dari server. */
    @Transaction
    suspend fun replaceAll(apps: List<WhitelistedAppEntity>) {
        clear()
        upsertAll(apps)
    }
}
