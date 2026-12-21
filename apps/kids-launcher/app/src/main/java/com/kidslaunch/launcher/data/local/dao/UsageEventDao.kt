package com.kidslaunch.launcher.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kidslaunch.launcher.data.local.entity.UsageEventEntity
import kotlinx.coroutines.flow.Flow

data class PackageUsage(val packageName: String, val seconds: Long)

@Dao
interface UsageEventDao {

    @Insert
    suspend fun insert(event: UsageEventEntity): Long

    /** Batch yang belum di-sync, terlama dulu. Server menerima maks 500 event per request. */
    @Query("SELECT * FROM usage_events WHERE synced = 0 ORDER BY occurredAtMillis ASC LIMIT :limit")
    suspend fun getUnsynced(limit: Int): List<UsageEventEntity>

    @Query("UPDATE usage_events SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>)

    /** Total detik pemakaian (hanya APP_CLOSE yang dihitung, sama seperti server) dalam rentang waktu. */
    @Query(
        "SELECT COALESCE(SUM(durationSeconds), 0) FROM usage_events " +
            "WHERE eventType = 'APP_CLOSE' AND occurredAtMillis >= :fromMillis AND occurredAtMillis < :toMillis",
    )
    suspend fun sumDurationSeconds(fromMillis: Long, toMillis: Long): Long

    /** Seperti [sumDurationSeconds] tetapi per app; memancarkan ulang setiap ada event baru. */
    @Query(
        "SELECT packageName, SUM(durationSeconds) AS seconds FROM usage_events " +
            "WHERE eventType = 'APP_CLOSE' AND occurredAtMillis >= :fromMillis AND occurredAtMillis < :toMillis " +
            "GROUP BY packageName",
    )
    fun observeSecondsByPackage(fromMillis: Long, toMillis: Long): Flow<List<PackageUsage>>

    /** Hapus event yang sudah ter-sync dan lebih lama dari batas, agar DB lokal tidak membengkak. */
    @Query("DELETE FROM usage_events WHERE synced = 1 AND occurredAtMillis < :beforeMillis")
    suspend fun deleteSyncedBefore(beforeMillis: Long)
}
