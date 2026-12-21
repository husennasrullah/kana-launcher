package com.kidslaunch.launcher.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Bounded best-effort reports. A slow server must never suspend local enforcement. */
internal class BlockedAttemptReporter(scope: CoroutineScope, report: suspend (String) -> Unit) {
    private val pending = Channel<String>(Channel.CONFLATED)
    init {
        scope.launch { for (pkg in pending) report(pkg) }
    }
    fun offer(packageName: String) { pending.trySend(packageName) }
}
