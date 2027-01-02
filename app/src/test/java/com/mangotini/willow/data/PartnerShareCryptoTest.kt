package com.mangotini.willow.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartnerShareCryptoTest {
    private val passphrase = "partner-pass-2027"
    private val plain = "Willow partner view\nCycle start: 2027-01-01"

    @Test
    fun encrypt_thenDecrypt_returnsSameText() {
        val envelope = PartnerShareCrypto.encrypt(plain, passphrase)
        assertTrue(PartnerShareCrypto.isEncrypted(envelope))
        assertFalse(envelope.contains("partner view"))
        val opened = PartnerShareCrypto.decrypt(envelope, passphrase)
        assertTrue(opened is PartnerShareCrypto.OpenResult.Success)
        assertEquals(plain, (opened as PartnerShareCrypto.OpenResult.Success).plainText)
    }

    @Test
    fun twoEncryptions_differ() {
        val a = PartnerShareCrypto.encrypt(plain, passphrase)
        val b = PartnerShareCrypto.encrypt(plain, passphrase)
        assertFalse(a == b)
        assertFalse(JSONObject(a).getString("salt") == JSONObject(b).getString("salt"))
        assertFalse(JSONObject(a).getString("iv") == JSONObject(b).getString("iv"))
    }

    @Test
    fun wrongPassphrase_fails() {
        val envelope = PartnerShareCrypto.encrypt(plain, passphrase)
        val result = PartnerShareCrypto.decrypt(envelope, "wrong")
        assertTrue(result is PartnerShareCrypto.OpenResult.Error)
    }

    @Test
    fun tampered_fails() {
        val envelope = PartnerShareCrypto.encrypt(plain, passphrase)
        val root = JSONObject(envelope)
        val data = root.getString("data")
        root.put("data", if (data.first() == 'A') "B" + data.drop(1) else "A" + data.drop(1))
        val result = PartnerShareCrypto.decrypt(root.toString(), passphrase)
        assertTrue(result is PartnerShareCrypto.OpenResult.Error)
    }

    @Test
    fun shortPassphrase_rejected() {
        var threw = false
        try { PartnerShareCrypto.encrypt(plain, "short") } catch (_: IllegalArgumentException) { threw = true }
        assertTrue(threw)
    }

    @Test
    fun emptyPassphrase_rejected() {
        val envelope = PartnerShareCrypto.encrypt(plain, passphrase)
        val result = PartnerShareCrypto.decrypt(envelope, "")
        assertTrue(result is PartnerShareCrypto.OpenResult.Error)
    }

    @Test
    fun plainText_notTreatedAsEncrypted() {
        assertFalse(PartnerShareCrypto.isEncrypted(plain))
    }
}
