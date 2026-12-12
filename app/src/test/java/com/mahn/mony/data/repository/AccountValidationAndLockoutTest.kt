package com.mahn.mony.data.repository

import com.mahn.mony.core.security.SessionLockManager
import org.junit.Assert.*
import org.junit.Test

class AccountValidationAndLockoutTest {
    @Test
    fun usernameMustBeExactly6CharsAndPasswordExactly4Chars() {
        assertNull(AccountRepositoryImpl.validateCredentials("Mahn12", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn1", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn123", "9988"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn12", "998"))
        assertNotNull(AccountRepositoryImpl.validateCredentials("Mahn12", "99887"))
    }

    @Test
    fun lockoutDurationEscalatesAfterRepeatedFailures() {
        assertEquals(0L, SessionLockManager.computeLockoutDurationMs(4))
        assertEquals(30_000L, SessionLockManager.computeLockoutDurationMs(5))
        assertEquals(120_000L, SessionLockManager.computeLockoutDurationMs(8))
        assertEquals(300_000L, SessionLockManager.computeLockoutDurationMs(10))
    }
}
