package com.example

import com.example.data.SecurityUtils
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `admin control key verification works`() {
        assertTrue(
            SecurityUtils.verifyAdminKey(
                "FFADMIN123",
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

    @Test
    fun `firestore payment config defaults and enum parsing roundtrip`() {
        val config = com.example.data.FirestorePaymentConfig()
        assertEquals("", config.qrImageBase64)
        assertTrue(config.globalJoiningEnabled)

        TournamentCategory.entries.forEach { cat ->
            assertEquals(cat, TournamentCategory.fromRaw(cat.name))
        }
        TournamentStatus.entries.forEach { status ->
            assertEquals(status, TournamentStatus.fromRaw(status.name))
        }
    }
}
