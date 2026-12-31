package com.kidslaunch.launcher.data.local.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kidslaunch.launcher.data.remote.dto.CommandAck
import com.kidslaunch.shared.CommandStatus
import java.time.Instant
import com.kidslaunch.launcher.domain.CommandEffect
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.childSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "child_settings")

/** Hasil pairing yang disimpan di device. */
data class PairingInfo(
    val deviceId: String,
    val deviceName: String,
    /** JWT type "device" dari `POST /devices/pair`, dikirim sebagai Bearer di endpoint `/device/...`. */
    val deviceToken: String,
)

/**
 * Penyimpanan preferensi Kana Launcher: status pairing, PIN orang tua, aturan screen time (cache JSON),
 * dan waktu sync terakhir.
 */
@Singleton
class ChildSettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher,
) {
    private val store get() = context.childSettingsStore

    val deviceId: Flow<String?> = store.data.map { it[KEY_DEVICE_ID] }
    val deviceToken: Flow<String?> = store.data.map { cipher.decrypt(it[KEY_DEVICE_TOKEN]) }
    val deviceName: Flow<String?> = store.data.map { it[KEY_DEVICE_NAME] }

    /**
     * Sudah dipasangkan bila deviceId dan deviceToken ada. Sengaja tidak mendekripsi token: kunci Keystore
     * yang hilang tidak boleh terbaca sebagai "belum pairing" karena itu mematikan perlindungan.
     */
    val isPaired: Flow<Boolean> = store.data.map { it[KEY_DEVICE_ID] != null && it[KEY_DEVICE_TOKEN] != null }

    /** Server menolak token device ini; aturan lokal tetap berlaku sampai orang tua menghubungkan ulang. */
    val needsRelink: Flow<Boolean> = store.data.map { it[KEY_NEEDS_RELINK] ?: false }

    /** Hash PIN orang tua (untuk keluar dari mode anak). null = PIN belum dibuat. */
    val pinHash: Flow<String?> = store.data.map { it[KEY_PIN_HASH] }

    /** Aturan screen time terakhir dari server, dalam JSON (`GET /device/screen-time`). */
    val screenTimeRulesJson: Flow<String?> = store.data.map { it[KEY_SCREEN_TIME_JSON] }

    /** Epoch millis sync terakhir yang berhasil; 0 bila belum pernah. */
    val lastSyncAt: Flow<Long> = store.data.map { it[KEY_LAST_SYNC_AT] ?: 0L }

    /** Jumlah salah PIN berturut-turut dan batas waktu lockout (epoch millis). Disimpan agar tidak bisa di-reset dengan menutup app. */
    val pinFailedCount: Flow<Int> = store.data.map { it[KEY_PIN_FAILED] ?: 0 }
    val pinLockedUntil: Flow<Long> = store.data.map { it[KEY_PIN_LOCKED_UNTIL] ?: 0L }

    /** Pesan dari orang tua yang belum dibaca anak (diisi KidsFcmService di Sub-Task 10). */
    val pendingMessage: Flow<String?> = store.data.map { it[KEY_PENDING_MESSAGE] }

    /** Dikunci jarak jauh (LOCK_NOW) sampai UNLOCK (diisi di Sub-Task 10). */
    val isRemoteLocked: Flow<Boolean> = store.data.map { it[KEY_REMOTE_LOCKED] ?: false }

    /** Menit tambahan dari EXTEND_TIME; hanya berlaku di hari (WIB) yang sama dengan [extraMinutesDate]. */
    val extraMinutes: Flow<Int> = store.data.map { it[KEY_EXTRA_MINUTES] ?: 0 }
    val extraMinutesDate: Flow<String?> = store.data.map { it[KEY_EXTRA_DATE] }

    /** App yang diblokir orang tua lewat BLOCK_APP (lokal; backend tidak mengubah whitelist). */
    val blockedPackages: Flow<Set<String>> = store.data.map { it[KEY_BLOCKED] ?: emptySet() }

    val protectionConsent: Flow<Boolean> = store.data.map { it[KEY_PROTECTION_CONSENT] ?: false }
    val basicProtectionChosen: Flow<Boolean> = store.data.map { it[KEY_BASIC_PROTECTION] ?: false }

    suspend fun chooseProtection(consent: Boolean, basic: Boolean) {
        store.edit {
            it[KEY_PROTECTION_CONSENT] = consent
            it[KEY_BASIC_PROTECTION] = basic
        }
    }

    private val seenStars = intPreferencesKey("komi_seen_stars")
    suspend fun consumeKomiStars(total: Int): Int {
        var gained = 0
        store.edit { prefs ->
            val previous = prefs[seenStars]
            gained = com.kidslaunch.launcher.domain.newKomiStars(previous, total)
            if (previous == null || gained > 0) prefs[seenStars] = total
        }
        return gained
    }

    private val komiKey = stringPreferencesKey("komi_accessory")
    val komiAccessory = store.data.map { it[komiKey].orEmpty() }
    suspend fun wearKomi(id: String) { store.edit { it[komiKey] = id } }

    val missionJson = store.data.map { it[MISSION_BOARD] }
    val pendingMissions = store.data.map { it[MISSION_PENDING].orEmpty() }

    suspend fun queueMission(key: String) {
        store.edit { it[MISSION_PENDING] = it[MISSION_PENDING].orEmpty() + key }
    }

    suspend fun saveMissions(deviceId: String, json: String, valid: Set<String>) {
        store.edit {
            if (it[KEY_DEVICE_ID] == deviceId) {
                it[MISSION_BOARD] = json
                it[MISSION_PENDING] = it[MISSION_PENDING].orEmpty().intersect(valid)
            }
        }
    }

    suspend fun savePairing(info: PairingInfo) {
        store.edit {
            if (it[KEY_DEVICE_ID] != info.deviceId) {
                it.remove(MISSION_BOARD)
                it.remove(seenStars)
                it.remove(komiKey)
                it.remove(MISSION_PENDING)
            }
            it[KEY_DEVICE_ID] = info.deviceId
            it[KEY_DEVICE_NAME] = info.deviceName
            it[KEY_DEVICE_TOKEN] = encryptOrPlain(info.deviceToken)
            it.remove(KEY_NEEDS_RELINK)
        }
    }

    suspend fun setNeedsRelink(value: Boolean) {
        if (needsRelink.first() == value) return
        store.edit { it[KEY_NEEDS_RELINK] = value }
    }

    /** Enkripsi token dari versi lama di tempat; pairing dan PIN tidak berubah. */
    suspend fun migrateLegacyToken() {
        val current = store.data.first()[KEY_DEVICE_TOKEN] ?: return
        if (cipher.isEncrypted(current)) return
        store.edit { p ->
            p[KEY_DEVICE_TOKEN]?.takeUnless(cipher::isEncrypted)?.let { p[KEY_DEVICE_TOKEN] = encryptOrPlain(it) }
        }
    }

    /** Keystore sebagian HP bisa gagal. Token polos (dicoba lagi saat app mulai) lebih baik daripada pairing gagal. */
    private fun encryptOrPlain(token: String): String = try {
        cipher.encrypt(token)
    } catch (e: Exception) {
        Log.w("ChildSettings", "Keystore gagal; token belum terenkripsi", e)
        token
    }

    suspend fun savePinHash(hash: String) {
        store.edit { it[KEY_PIN_HASH] = hash }
    }

    suspend fun saveScreenTimeRulesJson(json: String) {
        store.edit { it[KEY_SCREEN_TIME_JSON] = json }
    }

    suspend fun savePinAttemptState(failedCount: Int, lockedUntilMillis: Long) {
        store.edit {
            it[KEY_PIN_FAILED] = failedCount
            it[KEY_PIN_LOCKED_UNTIL] = lockedUntilMillis
        }
    }

    suspend fun clearPendingMessage() {
        store.edit { it.remove(KEY_PENDING_MESSAGE) }
    }

    /** Commit the effect and its receipt together, including when FCM races polling. */
    suspend fun applyCommand(
        id: String, effect: CommandEffect, dateWib: String, sequence: Int, created: Long, now: Long,
    ): CommandAck {
        lateinit var receipt: CommandAck
        store.edit { receipt = applyCommandOnce(it, id, effect, dateWib, sequence, created, now) }
        return receipt
    }

    /** Buang paket yang sudah tidak ada di whitelist server supaya daftar tidak menumpuk selamanya. */
    suspend fun pruneBlockedPackages(keep: Set<String>) {
        store.edit { prefs ->
            val current = prefs[KEY_BLOCKED] ?: return@edit
            val pruned = current.intersect(keep)
            if (pruned.size != current.size) prefs[KEY_BLOCKED] = pruned
        }
    }

    suspend fun saveLastSyncAt(epochMillis: Long) {
        store.edit { it[KEY_LAST_SYNC_AT] = epochMillis }
    }

    /**
     * Buka kunci jarak jauh dari HP anak sendiri, setelah PIN orang tua benar.
     * Nomor urut kunci terakhir disimpan sampai berhasil dilaporkan ke server.
     */
    suspend fun unlockLocally() {
        store.edit {
            it[KEY_REMOTE_LOCKED] = false
            it[KEY_UNLOCK_REPORT] = it[lastLockSequence] ?: 0
        }
    }

    /** Nomor urut kunci yang dibuka lokal dan belum dilaporkan; null bila tidak ada. */
    suspend fun pendingUnlockReport(): Int? = store.data.first()[KEY_UNLOCK_REPORT]

    suspend fun clearUnlockReport() {
        store.edit { it.remove(KEY_UNLOCK_REPORT) }
    }

    /** Hapus semua data (hanya saat server memastikan device dihapus orang tua). */
    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    internal companion object {
        private val lastLockSequence = intPreferencesKey("last_lock_sequence")
        private const val DAY_MS = 86_400_000L

        // Legacy entries contain only the ID. New ones preserve the first result across ACK retries.
        internal fun applyCommandOnce(
            prefs: MutablePreferences, id: String, effect: CommandEffect, dateWib: String,
            sequence: Int, created: Long, now: Long,
        ): CommandAck {
            val receipts = prefs[KEY_HANDLED_COMMANDS].orEmpty().split(',').filter { it.isNotEmpty() }
            receipts.find { it.substringBefore(':') == id }?.let {
                val time = it.substringAfter(':', "").toLongOrNull()
                return if (time == 0L) CommandAck(CommandStatus.FAILED)
                else CommandAck(CommandStatus.EXECUTED, time?.let { ms -> Instant.ofEpochMilli(ms).toString() })
            }
            val changesLock = effect == CommandEffect.Lock || effect == CommandEffect.Unlock
            val stale = changesLock && sequence <= (prefs[lastLockSequence] ?: 0)
            val failed = stale || sequence <= 0 || now - created >= DAY_MS || effect is CommandEffect.Invalid
            val entry = "$id:${if (failed) 0L else now}"
            prefs[KEY_HANDLED_COMMANDS] = (receipts + entry).takeLast(HANDLED_LIMIT).joinToString(",")
            if (failed) return CommandAck(CommandStatus.FAILED)
            if (changesLock) prefs[lastLockSequence] = sequence
            when (effect) {
                CommandEffect.Lock -> prefs[KEY_REMOTE_LOCKED] = true
                CommandEffect.Unlock -> prefs[KEY_REMOTE_LOCKED] = false
                is CommandEffect.ShowMessage -> prefs[KEY_PENDING_MESSAGE] = effect.message
                is CommandEffect.ExtendTime -> {
                    val current = if (prefs[KEY_EXTRA_DATE] == dateWib) prefs[KEY_EXTRA_MINUTES] ?: 0 else 0
                    prefs[KEY_EXTRA_MINUTES] = current + effect.minutes
                    prefs[KEY_EXTRA_DATE] = dateWib
                }
                is CommandEffect.BlockApp -> prefs[KEY_BLOCKED] = prefs[KEY_BLOCKED].orEmpty() + effect.packageName
                is CommandEffect.Invalid -> Unit
            }
            return CommandAck(CommandStatus.EXECUTED, Instant.ofEpochMilli(now).toString())
        }

        private val MISSION_BOARD = stringPreferencesKey("mission_board")
        private val MISSION_PENDING = stringSetPreferencesKey("mission_pending")
        private val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        private val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
        private val KEY_DEVICE_TOKEN = stringPreferencesKey("device_token")
        private val KEY_NEEDS_RELINK = booleanPreferencesKey("needs_relink")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        private val KEY_SCREEN_TIME_JSON = stringPreferencesKey("screen_time_rules_json")
        private val KEY_LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        private val KEY_PIN_FAILED = intPreferencesKey("pin_failed_count")
        private val KEY_PIN_LOCKED_UNTIL = longPreferencesKey("pin_locked_until")
        private val KEY_PENDING_MESSAGE = stringPreferencesKey("pending_message")
        private val KEY_REMOTE_LOCKED = booleanPreferencesKey("remote_locked")
        private val KEY_UNLOCK_REPORT = intPreferencesKey("unlock_report_sequence")
        private val KEY_EXTRA_MINUTES = intPreferencesKey("extra_minutes")
        private val KEY_EXTRA_DATE = stringPreferencesKey("extra_minutes_date")
        private val KEY_BLOCKED = stringSetPreferencesKey("blocked_packages")
        private val KEY_PROTECTION_CONSENT = booleanPreferencesKey("protection_consent_v1")
        private val KEY_BASIC_PROTECTION = booleanPreferencesKey("basic_protection_chosen")
        private val KEY_HANDLED_COMMANDS = stringPreferencesKey("handled_command_ids")
        private const val HANDLED_LIMIT = 100
    }
}
