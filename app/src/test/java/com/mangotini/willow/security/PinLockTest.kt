package com.mangotini.willow.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for the app-lock PIN hashing. */
class PinLockTest {

    @Test
    fun pinFormat_acceptsFourToEightDigitsOnly() {
        assertTrue(PinLock.isValidPinFormat("1234"))
        assertTrue(PinLock.isValidPinFormat("12345678"))
        assertFalse(PinLock.isValidPinFormat("123"))
        assertFalse(PinLock.isValidPinFormat("123456789"))
        assertFalse(PinLock.isValidPinFormat("12ab"))
        assertFalse(PinLock.isValidPinFormat(""))
    }

    @Test
    fun hashAndVerify_onlyTheRightPinMatches() {
        val salt = PinLock.newSalt()
        val hash = PinLock.hash("2468", salt)
        assertTrue(PinLock.verify("2468", salt, hash))
        assertFalse(PinLock.verify("2469", salt, hash))
        assertFalse(PinLock.verify("", salt, hash))
    }

    @Test
    fun theSamePinWithADifferentSalt_givesADifferentHash() {
        val first = PinLock.hash("1234", PinLock.newSalt())
        val second = PinLock.hash("1234", PinLock.newSalt())
        assertNotEquals(first, second)
        assertFalse(first.contains("1234"))
    }

    @Test
    fun verify_isFalseWhenNoPinIsStored() {
        assertFalse(PinLock.verify("1234", null, null))
        assertFalse(PinLock.verify("1234", "salt", null))
        assertFalse(PinLock.verify("1234", "not-base64!!", "also-not-base64!!"))
    }
}
