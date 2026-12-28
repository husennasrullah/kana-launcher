package com.kidslaunch.launcher.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.kidslaunch.launcher.BuildConfig
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.shared.CommandType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Menerima FCM data message (docs/teknis/arsitektur.md): `commandType`, `commandId`, `payload` (string JSON), `timestamp`.
 * Eksekusi dan ack dikerjakan [KidsRepository.executeCommand]; id yang sama dari polling tidak dieksekusi dua kali.
 */
@AndroidEntryPoint
class KidsFcmService : FirebaseMessagingService() {

    @Inject lateinit var repository: KidsRepository
    @Inject lateinit var settings: ChildSettingsDataStore

    override fun onNewToken(token: String) {
        // The callback runs on a worker thread. The periodic worker retries if offline.
        runBlocking {
            withTimeoutOrNull(4_000L) {
                if (settings.isPaired.first()) repository.pushFcmToken(token)
                    .onFailure { Log.w(TAG, "Pembaruan token FCM akan dicoba lagi") }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (BuildConfig.DEBUG) {
            val elapsed = System.currentTimeMillis() - message.sentTime
            Log.i(TAG, "FCM jedaMs=$elapsed prioritas=${message.priority} asal=${message.originalPriority}")
        }
        if (message.data["event"] == "COMMAND_AVAILABLE") {
            runBlocking {
                withTimeoutOrNull(4000L) {
                    if (settings.isPaired.first() && settings.deviceId.first() == message.data["deviceId"]) {
                        repository.pollPendingCommands()
                    }
                }
            }
            return
        }
        val commandId = message.data["commandId"] ?: return
        val type = message.data["commandType"]?.let { raw -> CommandType.values().firstOrNull { it.name == raw } }
        if (type == null) {
            Log.w(TAG, "commandType tidak dikenal: ${message.data["commandType"]}")
            return
        }
        val payload = parsePayload(message.data["payload"])

        // Firebase invokes this callback on a worker thread. Returning before the
        // DataStore commit lets onDestroy cancel the command. Bound the ACK wait,
        // then let normal polling retry any missing confirmation.
        val result = runBlocking {
            withTimeoutOrNull(3_000L) {
                if (!settings.isPaired.first()) return@withTimeoutOrNull Result.success(Unit)
                if (settings.deviceId.first() != message.data["deviceId"]) return@withTimeoutOrNull Result.success(Unit)
                val sequence = message.data["sequence"]?.toIntOrNull() ?: return@withTimeoutOrNull null
                val createdAt = message.data["timestamp"] ?: return@withTimeoutOrNull null
                repository.executeCommand(commandId, type, payload, sequence, createdAt)
            }
        }
        if (result?.isSuccess != true) Log.w(TAG, "Perintah $type belum terkonfirmasi, menunggu polling")
    }

    private fun parsePayload(raw: String?): JsonObject? =
        runCatching { JsonParser.parseString(raw ?: "{}") as? JsonObject }.getOrNull()

    private companion object {
        const val TAG = "KidsFcmService"
    }
}
