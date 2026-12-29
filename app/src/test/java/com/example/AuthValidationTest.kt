package com.example

import com.example.data.auth.AuthRateLimiter
import com.example.data.auth.AuthValidators
import com.example.data.auth.PasswordStrength
import com.example.data.auth.SUPPORTED_COUNTRY_CODES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AuthValidationTest {
    private val ghana = SUPPORTED_COUNTRY_CODES.first { it.iso == "GH" }
    private val uk = SUPPORTED_COUNTRY_CODES.first { it.iso == "GB" }

    @Test
    fun fullName_acceptsInternationalNames_andRejectsShortOrEmpty() {
        assertNull(AuthValidators.validateFullName("Ama Mensah"))
        assertNull(AuthValidators.validateFullName("José García-López"))
        assertNull(AuthValidators.validateFullName("Kwame Nkrumah"))
        assertNotNull(AuthValidators.validateFullName(""))
        assertNotNull(AuthValidators.validateFullName("A"))
        assertNotNull(AuthValidators.validateFullName("A".repeat(61)))
    }

    @Test
    fun username_enforcesFormat_normalization_andReservedFilter() {
        assertEquals("ama.creates", AuthValidators.normalizeUsername("@Ama.Creates "))
        assertNull(AuthValidators.validateUsername("ama.creates_1"))
        assertNotNull(AuthValidators.validateUsername("ab"))
        assertNotNull(AuthValidators.validateUsername("a".repeat(21)))
        assertNotNull(AuthValidators.validateUsername(".leading"))
        assertNotNull(AuthValidators.validateUsername("trailing."))
        assertNotNull(AuthValidators.validateUsername("two..dots"))
        assertNotNull(AuthValidators.validateUsername("admin"))
        assertNotNull(AuthValidators.validateUsername("kino"))
        assertNotNull(AuthValidators.validateUsername("support"))
    }

    @Test
    fun email_normalizesAndValidatesFormat() {
        assertEquals("creator@kino.app", AuthValidators.normalizeEmail("  Creator@Kino.APP "))
        assertNull(AuthValidators.validateEmail("creator@kino.app"))
        assertNotNull(AuthValidators.validateEmail("not-an-email"))
        assertNotNull(AuthValidators.validateEmail("missing@domain"))
        assertNotNull(AuthValidators.validateEmail(""))
    }

    @Test
    fun phone_supportsGhanaPlus233AndInternationalNumbers() {
        assertNull(AuthValidators.validateOptionalPhone(ghana, ""))
        assertNull(AuthValidators.validateOptionalPhone(ghana, "0241234567"))
        assertEquals("+233241234567", AuthValidators.formatE164Phone(ghana, "024 123 4567"))
        assertNotNull(AuthValidators.validateOptionalPhone(ghana, "1234"))
        assertNotNull(AuthValidators.validateRequiredPhone(ghana, ""))
        assertEquals("+447700900123", AuthValidators.formatE164Phone(uk, "07700 900123"))
    }

    @Test
    fun dateOfBirth_rejectsFutureAndUnderage_accepts13Plus() {
        val now = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 19, 12, 0, 0)
        }.timeInMillis
        val future = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2027, Calendar.JANUARY, 1, 0, 0, 0)
        }.timeInMillis
        val underage = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2016, Calendar.JANUARY, 1, 0, 0, 0)
        }.timeInMillis
        val validAdult = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2000, Calendar.JUNE, 15, 0, 0, 0)
        }.timeInMillis

        assertNotNull(AuthValidators.validateDateOfBirth(null, now))
        assertNotNull(AuthValidators.validateDateOfBirth(future, now))
        assertNotNull(AuthValidators.validateDateOfBirth(underage, now))
        assertNull(AuthValidators.validateDateOfBirth(validAdult, now))
        assertEquals("2000-06-15", AuthValidators.formatDobIso(validAdult))
    }

    @Test
    fun password_evaluatesStrengthAndRejectsCommonOrWeakPasswords() {
        val common = AuthValidators.evaluatePassword("Password1!")
        assertEquals(PasswordStrength.WEAK, common.strength)
        assertNotNull(common.error)

        val missingSpecial = AuthValidators.evaluatePassword("SecurePass99")
        assertNotNull(missingSpecial.error)

        val strong = AuthValidators.evaluatePassword("K!n0Cr3@tor#2026")
        assertEquals(PasswordStrength.VERY_STRONG, strong.strength)
        assertNull(strong.error)
    }

    @Test
    fun confirmPassword_detectsMismatch() {
        assertNull(AuthValidators.validateConfirmPassword("Abcdef1!", "Abcdef1!"))
        assertNotNull(AuthValidators.validateConfirmPassword("Abcdef1!", "Abcdef1?"))
        assertNotNull(AuthValidators.validateConfirmPassword("Abcdef1!", ""))
    }

    @Test
    fun rateLimiter_appliesProgressiveCooldown() {
        val limiter = AuthRateLimiter()
        val t0 = 1_000_000L
        repeat(4) { assertEquals(0, limiter.recordFailure(t0)) }
        assertEquals(30, limiter.recordFailure(t0))
        assertTrue(limiter.remainingCooldownSeconds(t0 + 5_000L) in 24..26)
        limiter.reset()
        assertEquals(0, limiter.remainingCooldownSeconds(t0))
    }
}
