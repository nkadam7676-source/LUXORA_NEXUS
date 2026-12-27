package com.example

import com.example.data.security.PasswordStrength
import com.example.data.security.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun passwordHashingAndVerification_worksWithSalt() {
        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPassword("Luxora@2026!", salt)
        assertTrue(SecurityUtils.verifyPassword("Luxora@2026!", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("WrongPass@123", salt, hash))
    }

    @Test
    fun uniqueUid_isTenDigitsStartingNonZero() {
        repeat(20) {
            val uid = SecurityUtils.generateUniqueUid()
            assertEquals(10, uid.length)
            assertTrue(uid.all { it.isDigit() })
            assertTrue(uid.first() != '0')
        }
    }

    @Test
    fun passwordStrength_classifiesCorrectly() {
        assertEquals(PasswordStrength.WEAK, SecurityUtils.evaluatePasswordStrength("abc"))
        assertEquals(PasswordStrength.VERY_STRONG, SecurityUtils.evaluatePasswordStrength("Luxora#Secure99"))
    }

    @Test
    fun emailValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(SecurityUtils.isValidEmail("user@luxoranexus.app"))
        assertFalse(SecurityUtils.isValidEmail("not-an-email"))
    }

    @Test
    fun formatInr_containsRupeeSymbol() {
        val formatted = SecurityUtils.formatInr(125050L)
        assertTrue(formatted.contains("₹"))
    }
}
