package com.example

import com.example.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun clientLoginId_formatIsValid() {
        val id = PasswordHasher.generateClientLoginId("Ananya Sharma")
        assertTrue(id.startsWith("PSP-ANAN-"))
        assertEquals(13, id.length)
    }

    @Test
    fun invitationCode_andOtp_formatsAreValid() {
        val code = PasswordHasher.generateInvitationCode()
        assertEquals(9, code.length)
        assertEquals('-', code[4])

        val otp = PasswordHasher.generateSixDigitOtp()
        assertEquals(6, otp.length)
        assertTrue(otp.all { it.isDigit() })
    }

    @Test
    fun phoneAndEmailValidation_workCorrectly() {
        assertEquals("919876543210", PasswordHasher.normalizePhone("+91 98765-43210"))
        assertTrue(PasswordHasher.isValidEmail("studio@photoselectpro.com"))
        assertFalse(PasswordHasher.isValidEmail("invalid-email"))
    }
}
