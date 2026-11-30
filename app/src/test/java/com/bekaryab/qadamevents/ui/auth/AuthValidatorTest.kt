package com.bekaryab.qadamevents.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun blankEmailIsRejected() {
        assertEquals("Enter your email", AuthValidator.emailError(""))
        assertEquals("Enter your email", AuthValidator.emailError("   "))
    }

    @Test
    fun malformedEmailIsRejected() {
        assertEquals(
            "Enter a valid email address",
            AuthValidator.emailError("student.kbtu.kz")
        )
        assertEquals(
            "Enter a valid email address",
            AuthValidator.emailError("student@")
        )
    }

    @Test
    fun nonKbtuDomainIsRejected() {
        assertEquals(
            "Use a @kbtu.kz email address",
            AuthValidator.emailError("student@gmail.com")
        )
        assertEquals(
            "Use a @kbtu.kz email address",
            AuthValidator.emailError("student@kbtu.kz.evil.com")
        )
    }

    @Test
    fun kbtuEmailIsAcceptedCaseInsensitively() {
        assertNull(AuthValidator.emailError("student@kbtu.kz"))
        assertNull(AuthValidator.emailError("Student.Name+test@KBTU.KZ"))
    }

    @Test
    fun shortOrBlankPasswordIsRejected() {
        assertEquals("Enter your password", AuthValidator.passwordError(""))
        assertEquals(
            "Password must be at least 6 characters",
            AuthValidator.passwordError("12345")
        )
    }

    @Test
    fun validPasswordIsAccepted() {
        assertNull(AuthValidator.passwordError("secret1"))
    }

    @Test
    fun mismatchedConfirmationIsRejected() {
        assertEquals(
            "Passwords do not match",
            AuthValidator.confirmPasswordError("secret1", "secret2")
        )
    }

    @Test
    fun matchingConfirmationIsAccepted() {
        assertNull(AuthValidator.confirmPasswordError("secret1", "secret1"))
    }
}
