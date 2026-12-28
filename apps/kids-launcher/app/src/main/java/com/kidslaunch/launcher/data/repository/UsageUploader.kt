package com.kidslaunch.launcher.data.repository

import com.kidslaunch.launcher.data.local.dao.UsageEventDao
import com.kidslaunch.launcher.data.remote.dto.ApiResponse
import com.kidslaunch.launcher.data.remote.dto.SyncUsageRequest
import com.kidslaunch.launcher.data.remote.dto.SyncUsageResponse
import com.kidslaunch.launcher.data.remote.dto.UsageEventRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.concurrent.TimeUnit

internal class UsageUploader(
    private val dao: UsageEventDao,
    private val send: suspend (SyncUsageRequest) -> ApiResponse<SyncUsageResponse>,
) {
    private val mutex = Mutex()

    // Hold the lock from selection through acknowledgement, including across batches.
    suspend fun upload(): Int = mutex.withLock {
        var total = 0
        while (true) {
            val batch = dao.getUnsynced(BATCH_SIZE)
            if (batch.isEmpty()) break
            val response = send(SyncUsageRequest(batch.map {
                UsageEventRequest(
                    eventId = "${it.occurredAtMillis}:${it.id}",
                    packageName = it.packageName,
                    durationSeconds = it.durationSeconds,
                    eventType = it.eventType,
                    timestamp = Instant.ofEpochMilli(it.occurredAtMillis).toString(),
                )
            }))
            check(response.success && response.data?.accepted == batch.size) {
                "Pengiriman laporan belum terkonfirmasi"
            }
            dao.markSynced(batch.map { it.id })
            total += batch.size
            if (batch.size < BATCH_SIZE) break
        }
        if (total > 0) dao.deleteSyncedBefore(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7))
        total
    }

    private companion object {
        const val BATCH_SIZE = 500
    }
}
