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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch {
            // Belum dipasangkan → token dikirim saat pairing
            if (!settings.isPaired.first()) return@launch
            repository.pushFcmToken()
                .onFailure { Log.w(TAG, "Gagal update FCM token: ${it.message}") }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val commandId = message.data["commandId"] ?: return
        val type = message.data["commandType"]?.let { raw -> CommandType.values().firstOrNull { it.name == raw } }
        if (type == null) {
            Log.w(TAG, "commandType tidak dikenal: ${message.data["commandType"]}")
            return
        }
        val payload = parsePayload(message.data["payload"])
        if (BuildConfig.DEBUG) Log.i(TAG, "Perintah FCM diterima: $type")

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

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun parsePayload(raw: String?): JsonObject? =
        runCatching { JsonParser.parseString(raw ?: "{}") as? JsonObject }.getOrNull()

    private companion object {
        const val TAG = "KidsFcmService"
    }
}
