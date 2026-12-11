package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SignUpValidationTest {

    @Test
    fun `step 1 validation validates name username date of birth and email`() {
        val refCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.NOVEMBER, 22, 12, 0, 0)
        }
        val nowMillis = refCal.timeInMillis

        val invalid = validateSignUpStep1(
            name = "",
            username = "a",
            dateOfBirth = "01/01/2020",
            email = "bad-email",
            nowMillis = nowMillis
        )
        assertFalse(invalid.isValid)
        assertNotNull(invalid.nameError)
        assertNotNull(invalid.usernameError)
        assertNotNull(invalid.dobError)
        assertNotNull(invalid.emailError)

        val valid = validateSignUpStep1(
            name = "Alex Rivera",
            username = "@alex_studio",
            dateOfBirth = "05/14/2001",
            email = "alex.rivera@example.com",
            nowMillis = nowMillis
        )
        assertTrue(valid.isValid)
        assertNull(valid.nameError)
        assertNull(valid.usernameError)
        assertNull(valid.dobError)
        assertNull(valid.emailError)
    }

    @Test
    fun `username sanitization and dob formatting produce clean outputs`() {
        assertEquals("alex_studio", sanitizeSignUpUsername("@Alex Studio!"))

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2000, Calendar.MARCH, 9, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("03/09/2000", formatUtcMillisToDob(cal.timeInMillis))
    }

    @Test
    fun `step 2 password validation enforces length letter and digit`() {
        val tooShort = validateSignUpPassword("Ab12")
        assertFalse(tooShort.isValid)
        assertFalse(tooShort.hasMinLength)

        val missingDigit = validateSignUpPassword("PasswordOnly")
        assertFalse(missingDigit.isValid)
        assertTrue(missingDigit.hasMinLength)
        assertTrue(missingDigit.hasLetter)
        assertFalse(missingDigit.hasDigit)

        val strong = validateSignUpPassword("Pixgram2026")
        assertTrue(strong.isValid)
        assertEquals(1.0f, strong.strengthScore, 0.01f)
    }
}
