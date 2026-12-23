package com.mangotini.willow.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores and checks the optional app-lock PIN. Only a salted PBKDF2 hash is saved; the PIN
 * itself is never written to disk and never leaves the phone.
 */
object PinLock {

    const val MIN_PIN_LENGTH = 4
    const val MAX_PIN_LENGTH = 8
    const val ITERATIONS = 60_000
    val IDLE_CHOICES = listOf(1, 5, 15)

    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it.isDigit() }

    fun newSalt(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hash(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(bytes)
    }

    /** Constant-time check so a wrong PIN cannot be guessed faster by timing. */
    fun verify(pin: String, saltBase64: String?, expectedHash: String?): Boolean {
        if (saltBase64 == null || expectedHash == null || pin.isEmpty()) return false
        return runCatching {
            val actual = Base64.getDecoder().decode(hash(pin, saltBase64))
            val expected = Base64.getDecoder().decode(expectedHash)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }
}
