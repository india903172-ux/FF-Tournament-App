package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {
    const val DEFAULT_ADMIN_KEY_SALT = "ff_tiger_admin_v1"
    // SHA-256("ff_tiger_admin_v1:FFADMIN123")
    const val DEFAULT_ADMIN_KEY_HASH = "7459f781fa6ab4fdae3d6c35aa7557045cfcc1722bedefb694e6b41727fcfffb"

    fun generateSaltHex(bytes: Int = 16): String {
        val random = SecureRandom()
        val buffer = ByteArray(bytes)
        random.nextBytes(buffer)
        return buffer.joinToString("") { "%02x".format(it) }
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
