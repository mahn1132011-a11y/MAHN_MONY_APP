package com.mahn.mony.core.security

import org.junit.Assert.*
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun passwordIsHashedWithSaltAndVerifiedCorrectly() {
        val raw = "A9#x"
        val h1 = PasswordHasher.hashPassword(raw)
        val h2 = PasswordHasher.hashPassword(raw)
        assertNotEquals(raw, h1.hashBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(PasswordHasher.verifyPassword(raw, h1.hashBase64, h1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("B9#x", h1.hashBase64, h1.saltBase64))
    }
}
