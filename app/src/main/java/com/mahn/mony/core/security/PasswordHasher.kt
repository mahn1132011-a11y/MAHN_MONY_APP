package com.mahn.mony.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(val hashBase64: String, val saltBase64: String)

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPassword(password: String, saltBase64: String = generateSaltBase64()): HashedPassword {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            HashedPassword(Base64.getEncoder().encodeToString(hashBytes), saltBase64)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(candidatePassword: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        val candidate = hashPassword(candidatePassword, storedSaltBase64)
        val a = Base64.getDecoder().decode(candidate.hashBase64)
        val b = Base64.getDecoder().decode(storedHashBase64)
        return MessageDigest.isEqual(a, b)
    }
}
