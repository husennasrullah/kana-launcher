package com.kidslaunch.launcher.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.JsonObject
import com.google.gson.JsonParser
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
import javax.inject.Inject

/**
 * Menerima FCM data message (AGENT.md 7.D): `commandType`, `commandId`, `payload` (string JSON), `timestamp`.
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

        // Layanan FCM diberi ±10 detik; kerjakan di scope sendiri dan jangan memblokir callback
        scope.launch {
            if (!settings.isPaired.first()) return@launch
            repository.executeCommand(commandId, type, payload)
                .onFailure { Log.w(TAG, "Gagal mengeksekusi $type ($commandId): ${it.message}") }
        }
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
