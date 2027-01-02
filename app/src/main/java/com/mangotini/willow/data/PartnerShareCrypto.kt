package com.mangotini.willow.data

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts a partner share card on the phone with a passphrase the user chooses.
 *
 * Rule: the card text is sealed with AES-256-GCM. The key comes from PBKDF2-HMAC-SHA256
 * with a random 16-byte salt and 600,000 iterations. A random 12-byte IV is used per card,
 * so two encryptions of the same card differ. A wrong passphrase or a changed file fails to
 * open. Nothing is uploaded and no account is used; the passphrase is the only key and Willow
 * cannot recover it.
 */
object PartnerShareCrypto {

    const val FORMAT = "willow-share-card"
    const val VERSION = 1
    const val ITERATIONS = 600_000
    const val MIN_PASSPHRASE_LENGTH = 8

    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    sealed interface OpenResult {
        data class Success(val plainText: String) : OpenResult
        data class Error(val message: String) : OpenResult
    }

    fun isEncrypted(text: String): Boolean {
        val trimmed = text.trim()
        if (!trimmed.startsWith("{")) return false
        return runCatching { JSONObject(trimmed).optString("format") == FORMAT }.getOrDefault(false)
    }

    fun encrypt(plainText: String, passphrase: String): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH)
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(passphrase, salt, ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val sealed = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("iterations", ITERATIONS)
            put("salt", encoder.encodeToString(salt))
            put("iv", encoder.encodeToString(iv))
            put("data", encoder.encodeToString(sealed))
        }.toString(2)
    }

    fun decrypt(envelopeText: String, passphrase: String): OpenResult {
        if (passphrase.isEmpty()) return OpenResult.Error("Enter the passphrase.")
        val root = runCatching { JSONObject(envelopeText.trim()) }.getOrNull()
            ?: return OpenResult.Error("Not an encrypted Willow share card.")
        if (root.optString("format") != FORMAT) return OpenResult.Error("Not an encrypted Willow share card.")
        val iterations = root.optInt("iterations", 0)
        if (iterations !in 10_000..2_000_000) return OpenResult.Error("Damaged file.")
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(root.getString("salt"))
            val iv = decoder.decode(root.getString("iv"))
            val sealed = decoder.decode(root.getString("data"))
            if (iv.size != IV_BYTES) return OpenResult.Error("Damaged file.")
            val key = deriveKey(passphrase, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            val plain = cipher.doFinal(sealed)
            OpenResult.Success(String(plain, Charsets.UTF_8))
        } catch (_: Exception) {
            OpenResult.Error("The passphrase did not open this card.")
        }
    }

    internal fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
