package com.example

import com.example.data.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `password hashing and verification works`() {
        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPassword("Tiger@2026", salt)
        assertNotEquals("Tiger@2026", hash)
        assertTrue(SecurityUtils.verifyPassword("Tiger@2026", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("WrongPass", salt, hash))
    }

    @Test
    fun `admin control key verification works`() {
        assertTrue(
            SecurityUtils.verifyAdminKey(
                "TIGER-FF-9082",
                SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
                SecurityUtils.DEFAULT_ADMIN_KEY_HASH
            )
        )
        assertFalse(
            SecurityUtils.verifyAdminKey(
                "INVALID-KEY",
                SecurityUtils.DEFAULT_ADMIN_KEY_SALT,
                SecurityUtils.DEFAULT_ADMIN_KEY_HASH
            )
        )
    }

    @Test
    fun `addition is correct`() {
        assertEquals(4, 2 + 2)
    }
}
