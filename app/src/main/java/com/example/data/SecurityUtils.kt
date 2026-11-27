package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {
    const val DEFAULT_ADMIN_KEY_SALT = "ff_tiger_admin_v1"
    const val DEFAULT_ADMIN_KEY_HASH = "5ae0191a1bec4301a6211583f759b0c5d34c48f25ec78dd8f0cdb57c43f319ef"

    private const val PBKDF2_ITERATIONS = 10000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltHex(bytes: Int = 16): String {
        val random = SecureRandom()
        val buffer = ByteArray(bytes)
        random.nextBytes(buffer)
        return buffer.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, saltHex: String): String {
        return try {
            val spec = PBEKeySpec(password.toCharArray(), saltHex.toByteArray(Charsets.UTF_8), PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            sha256("$saltHex:$password")
        }
    }

    fun verifyPassword(password: String, saltHex: String, expectedHash: String): Boolean {
        val actual = hashPassword(password, saltHex)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun hashAdminKey(rawKey: String, salt: String): String {
        return sha256("$salt:${rawKey.trim()}")
    }

    fun verifyAdminKey(rawKey: String, salt: String, expectedHash: String): Boolean {
        val actual = hashAdminKey(rawKey, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
