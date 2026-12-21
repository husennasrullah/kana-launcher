package com.kidslaunch.launcher.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash PIN orang tua dengan PBKDF2-HMAC-SHA256 + salt acak.
 * Format tersimpan: `pbkdf2$<iterasi>$<salt base64>$<hash base64>`.
 */
object PinHasher {
    const val PIN_LENGTH = 6
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun isValidFormat(pin: String): Boolean = pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    fun hash(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        return format(ITERATIONS, salt, derive(pin, salt, ITERATIONS))
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split('$')
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        return runCatching {
            val salt = Base64.getDecoder().decode(parts[2])
            val expected = Base64.getDecoder().decode(parts[3])
            MessageDigest.isEqual(expected, derive(pin, salt, iterations))
        }.getOrDefault(false)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    }

    private fun format(iterations: Int, salt: ByteArray, hash: ByteArray): String {
        val enc = Base64.getEncoder()
        return "pbkdf2$$iterations$${enc.encodeToString(salt)}$${enc.encodeToString(hash)}"
    }
}
