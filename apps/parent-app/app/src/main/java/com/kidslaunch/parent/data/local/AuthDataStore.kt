package com.kidslaunch.parent.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authStore by preferencesDataStore(name = "parent_auth")

/** Profil singkat yang dikembalikan server saat login/register. */
data class UserProfile(val id: String, val name: String, val email: String)

/** Bagian AuthDataStore yang dipakai lapisan jaringan; dipisah supaya bisa dites tanpa Android. */
interface TokenStore {
    val accessToken: Flow<String?>
    val refreshToken: Flow<String?>
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun clear()
}

/** Token JWT terenkripsi di DataStore; profil singkat tetap berupa preferences biasa. */
@Singleton
class AuthDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher,
) : TokenStore {
    private val store get() = context.authStore

    override val accessToken: Flow<String?> = store.data.map { cipher.decrypt(it[ACCESS])?.takeIf(String::isNotBlank) }
    override val refreshToken: Flow<String?> = store.data.map { cipher.decrypt(it[REFRESH])?.takeIf(String::isNotBlank) }

    /** Dianggap login selama refresh token ada; access token yang kedaluwarsa diperbarui otomatis. */
    val isLoggedIn: Flow<Boolean> = refreshToken.map { it != null }

    val profile: Flow<UserProfile?> = store.data.map { p -> p.toProfile() }

    suspend fun saveSession(accessToken: String, refreshToken: String, user: UserProfile) {
        store.edit {
            it[ACCESS] = cipher.encrypt(accessToken)
            it[REFRESH] = cipher.encrypt(refreshToken)
            it[USER_ID] = user.id
            it[NAME] = user.name
            it[EMAIL] = user.email
        }
    }

    /** Dipakai saat rotasi refresh token; profil tidak berubah. */
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        store.edit {
            it[ACCESS] = cipher.encrypt(accessToken)
            it[REFRESH] = cipher.encrypt(refreshToken)
        }
    }

    /** Migrasi sesi lama tanpa logout atau penghapusan profil. */
    suspend fun migrateLegacyTokens() {
        store.edit { p ->
            listOf(ACCESS, REFRESH).forEach { key ->
                p[key]?.takeIf { it.isNotBlank() && !cipher.isEncrypted(it) }?.let { p[key] = cipher.encrypt(it) }
            }
        }
    }

    suspend fun updateProfileName(name: String) {
        store.edit { it[NAME] = name }
    }

    override suspend fun clear() {
        store.edit { it.clear() }
    }

    private fun Preferences.toProfile(): UserProfile? {
        val id = this[USER_ID] ?: return null
        return UserProfile(id = id, name = this[NAME].orEmpty(), email = this[EMAIL].orEmpty())
    }

    private companion object {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val NAME = stringPreferencesKey("user_name")
        val EMAIL = stringPreferencesKey("user_email")
    }
}
