package com.kidslaunch.launcher.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockedAttemptReporterTest {
    @Test fun `slow report cannot suspend enforcement and backlog remains bounded`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val next = CompletableDeferred<String>()
        val reports = mutableListOf<String>()
        try {
            val reporter = BlockedAttemptReporter(scope) {
                reports += it
                if (reports.size == 1) {
                    entered.complete(Unit)
                    release.await()
                } else next.complete(it)
            }
            reporter.offer("first")
            withTimeout(2_000) { entered.await() }
            // Simulate many local enforcement ticks while server has not answered.
            repeat(10_000) { reporter.offer("blocked-$it") }
            assertEquals(listOf("first"), reports)
            release.complete(Unit)
            assertEquals("blocked-9999", withTimeout(2_000) { next.await() })
        } finally { scope.cancel() }
    }
}
