package com.mangotini.willow.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the database passphrase on this phone, sealed with a key that lives in the Android
 * keystore. The passphrase is random and never leaves the phone. On first run it is generated
 * here, so people who do not use App lock open the app with no extra prompt.
 *
 * The keystore key is never backed up, so a copy of the database file alone cannot be opened.
 */
object DatabaseKeyVault {

    private const val PREFS = "willow_db_key_vault"
    private const val KEY_NAME = "db_passphrase"
    private const val ALIAS = "willow-db-key-wrap"
    private const val KEY_BITS = 256
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PASSPHRASE_BYTES = 32

    /** Returns the passphrase sealed on this phone, creating and sealing one on first run. */
    fun getOrCreatePassphrase(context: Context): String {
        unwrap(context)?.let { return it }
        val random = ByteArray(PASSPHRASE_BYTES)
        SecureRandom().nextBytes(random)
        val passphrase = Base64.encodeToString(random, Base64.NO_WRAP)
        if (!wrap(context, passphrase)) error("Could not seal the database key")
        return passphrase
    }

    /** True when a sealed passphrase already exists on this phone. */
    fun hasPassphrase(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .contains(KEY_NAME)

    /** Seals [passphrase] with the keystore key. Returns false if the keystore is not usable. */
    private fun wrap(context: Context, passphrase: String): Boolean = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val sealed = cipher.doFinal(passphrase.toByteArray(Charsets.UTF_8))
        val blob = cipher.iv + sealed
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NAME, Base64.encodeToString(blob, Base64.NO_WRAP))
            .commit()
    }.getOrDefault(false)

    private fun unwrap(context: Context): String? = runCatching {
        val stored = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NAME, null) ?: return null
        val blob = Base64.decode(stored, Base64.NO_WRAP)
        if (blob.size <= IV_BYTES) return null
        val iv = blob.copyOfRange(0, IV_BYTES)
        val sealed = blob.copyOfRange(IV_BYTES, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(sealed), Charsets.UTF_8)
    }.getOrNull()

    /** Forgets the sealed passphrase. Only used when all data is erased. */
    fun clear(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_NAME)
                .commit()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build()
        )
        return generator.generateKey()
    }
}
