package com.kidslaunch.launcher.data.local.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
 * Penyimpanan preferensi Kids Launcher: status pairing, PIN orang tua, aturan screen time (cache JSON),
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

    suspend fun savePairing(info: PairingInfo) {
        store.edit {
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

    suspend fun savePendingMessage(message: String) {
        store.edit { it[KEY_PENDING_MESSAGE] = message }
    }

    suspend fun clearPendingMessage() {
        store.edit { it.remove(KEY_PENDING_MESSAGE) }
    }

    suspend fun setRemoteLocked(locked: Boolean) {
        store.edit { it[KEY_REMOTE_LOCKED] = locked }
    }

    /** Tambah [minutes] untuk hari [dateWib] (yyyy-MM-dd). Ganti hari = hitungan mulai dari awal. */
    suspend fun addExtraMinutes(minutes: Int, dateWib: String) {
        store.edit {
            val sameDay = it[KEY_EXTRA_DATE] == dateWib
            it[KEY_EXTRA_MINUTES] = (if (sameDay) it[KEY_EXTRA_MINUTES] ?: 0 else 0) + minutes
            it[KEY_EXTRA_DATE] = dateWib
        }
    }

    /**
     * Tandai command sudah ditangani. Atomik di dalam satu `edit`, jadi FCM dan polling yang berlomba
     * untuk command yang sama hanya satu yang mendapat `true` (efek tidak dijalankan dua kali).
     * Menyimpan [HANDLED_LIMIT] id terakhir, urutan terlama dulu.
     */
    suspend fun claimCommand(id: String): Boolean {
        var claimed = false
        store.edit {
            val ids = it[KEY_HANDLED_COMMANDS].orEmpty().split(',').filter { s -> s.isNotEmpty() }
            if (id !in ids) {
                claimed = true
                it[KEY_HANDLED_COMMANDS] = (ids + id).takeLast(HANDLED_LIMIT).joinToString(",")
            }
        }
        return claimed
    }

    suspend fun addBlockedPackage(packageName: String) {
        store.edit { it[KEY_BLOCKED] = (it[KEY_BLOCKED] ?: emptySet()) + packageName }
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

    /** Hapus semua data (hanya saat server memastikan device dihapus orang tua). */
    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    private companion object {
        val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
        val KEY_DEVICE_TOKEN = stringPreferencesKey("device_token")
        val KEY_NEEDS_RELINK = booleanPreferencesKey("needs_relink")
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        val KEY_SCREEN_TIME_JSON = stringPreferencesKey("screen_time_rules_json")
        val KEY_LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val KEY_PIN_FAILED = intPreferencesKey("pin_failed_count")
        val KEY_PIN_LOCKED_UNTIL = longPreferencesKey("pin_locked_until")
        val KEY_PENDING_MESSAGE = stringPreferencesKey("pending_message")
        val KEY_REMOTE_LOCKED = booleanPreferencesKey("remote_locked")
        val KEY_EXTRA_MINUTES = intPreferencesKey("extra_minutes")
        val KEY_EXTRA_DATE = stringPreferencesKey("extra_minutes_date")
        val KEY_BLOCKED = stringSetPreferencesKey("blocked_packages")
        val KEY_PROTECTION_CONSENT = booleanPreferencesKey("protection_consent_v1")
        val KEY_BASIC_PROTECTION = booleanPreferencesKey("basic_protection_chosen")
        val KEY_HANDLED_COMMANDS = stringPreferencesKey("handled_command_ids")
        const val HANDLED_LIMIT = 100
    }
}
