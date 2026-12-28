package com.kidslaunch.launcher.data.repository

import com.kidslaunch.launcher.data.local.dao.UsageEventDao
import com.kidslaunch.launcher.data.local.entity.UsageEventEntity
import com.kidslaunch.launcher.data.remote.dto.ApiResponse
import com.kidslaunch.launcher.data.remote.dto.SyncUsageResponse
import com.kidslaunch.shared.UsageEventType
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UsageUploaderTest {
    private class Queue(size: Int) : UsageEventDao {
        val pending = (1L..size.toLong()).associateWith {
            UsageEventEntity(it, "test.app", 3, UsageEventType.APP_CLOSE, it)
        }.toMutableMap()

        override suspend fun getUnsynced(limit: Int) = pending.values.take(limit)
        override suspend fun markSynced(ids: List<Long>) { ids.forEach { pending.remove(it) } }
        override suspend fun deleteSyncedBefore(beforeMillis: Long) = Unit
        override suspend fun insert(event: UsageEventEntity) = error("unused")
        override suspend fun sumDurationSeconds(fromMillis: Long, toMillis: Long) = error("unused")
        override fun observeSecondsByPackage(fromMillis: Long, toMillis: Long) = error("unused")
    }

    private fun accepted(size: Int) = ApiResponse(true, SyncUsageResponse(size), null)

    @Test fun overlappingUploadsDrainOnce() = runBlocking {
        val sizes = mutableListOf<Int>()
        val uploader = UsageUploader(Queue(1084)) {
            sizes.add(it.events.size)
            yield()
            accepted(it.events.size)
        }
        val first = async { uploader.upload() }
        val second = async { uploader.upload() }
        assertEquals(1084, first.await() + second.await())
        assertEquals(listOf(500, 500, 84), sizes)
    }

    @Test fun recoverySkipsPreviouslyAcknowledgedBatch() = runBlocking {
        val queue = Queue(501)
        var calls = 0
        val uploader = UsageUploader(queue) {
            if (++calls == 2) throw IOException("offline")
            accepted(it.events.size)
        }
        assertTrue(runCatching { uploader.upload() }.exceptionOrNull() is IOException)
        assertEquals(setOf(501L), queue.pending.keys)
        assertEquals(1, uploader.upload())
        assertEquals(0, uploader.upload())
        assertEquals(3, calls)
    }

    @Test fun retrySendsSameDistinctEventIds() = runBlocking {
        val queue = Queue(2)
        val batches = mutableListOf<List<String>>()
        val uploader = UsageUploader(queue) { request ->
            batches.add(request.events.map { it.eventId })
            if (batches.size == 1) throw IOException("ACK lost")
            accepted(2)
        }
        assertTrue(runCatching { uploader.upload() }.isFailure)
        assertEquals(2, uploader.upload())
        assertEquals(2, batches.first().distinct().size)
        assertEquals(batches.first(), batches.last())
    }

    @Test fun incompleteAcknowledgementKeepsData() = runBlocking {
        val queue = Queue(2)
        val uploader = UsageUploader(queue) { accepted(1) }
        assertTrue(runCatching { uploader.upload() }.isFailure)
        assertEquals(2, queue.pending.size)
    }
}
