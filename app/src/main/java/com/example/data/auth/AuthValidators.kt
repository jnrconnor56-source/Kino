package com.example.data.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class CountryCode(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flag: String,
    val minLocalDigits: Int = 7,
    val maxLocalDigits: Int = 12,
)

val SUPPORTED_COUNTRY_CODES: List<CountryCode> = listOf(
    CountryCode("GH", "Ghana", "+233", "GH", 9, 10),
    CountryCode("NG", "Nigeria", "+234", "NG", 10, 11),
    CountryCode("KE", "Kenya", "+254", "KE", 9, 10),
    CountryCode("ZA", "South Africa", "+27", "ZA", 9, 10),
    CountryCode("GB", "United Kingdom", "+44", "GB", 9, 11),
    CountryCode("US", "United States", "+1", "US", 10, 10),
    CountryCode("CA", "Canada", "+1", "CA", 10, 10),
    CountryCode("DE", "Germany", "+49", "DE", 7, 12),
    CountryCode("FR", "France", "+33", "FR", 9, 10),
    CountryCode("ES", "Spain", "+34", "ES", 9, 9),
    CountryCode("IN", "India", "+91", "IN", 10, 10),
    CountryCode("BR", "Brazil", "+55", "BR", 10, 11),
    CountryCode("AE", "United Arab Emirates", "+971", "AE", 8, 9),
    CountryCode("AU", "Australia", "+61", "AU", 9, 10),
    CountryCode("JP", "Japan", "+81", "JP", 9, 11),
)

val KINO_ONBOARDING_INTERESTS: List<String> = listOf(
    "Comedy",
    "Entertainment",
    "Music",
    "Dance",
    "Sports",
    "Gaming",
    "Education",
    "Technology",
    "Fashion",
    "Beauty",
    "Lifestyle",
    "Food",
    "Travel",
    "News",
    "Business",
    "Photography",
)

val KINO_GENDER_OPTIONS: List<String> = listOf(
    "Male",
    "Female",
    "Prefer not to say",
    "Custom",
)

private val RESERVED_USERNAMES = setOf(
    "admin", "administrator", "kino", "kinoapp", "official", "support", "help",
    "moderator", "mod", "staff", "system", "security", "root", "null", "undefined",
    "about", "privacy", "terms", "login", "signup", "settings", "explore", "discover",
    "home", "inbox", "profile", "studio", "creator", "billing", "wallet",
)

private val BLOCKED_USERNAME_TERMS = listOf(
    "fuck", "shit", "bitch", "nigger", "faggot", "scam", "phish",
)

private val COMMON_COMPROMISED_PASSWORDS = setOf(
    "password", "password1", "password1!", "password123", "p@ssword1", "p@ssw0rd",
    "12345678", "123456789", "1234567890", "qwerty123", "qwertyui", "qwerty1!",
    "letmein1!", "welcome1!", "admin123", "admin123!", "iloveyou1", "abc12345!",
    "kino1234", "kino1234!", "kino2024!", "kino2025!", "kino2026!", "changeme1!",
)

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
private val USERNAME_REGEX = Regex("^[a-z0-9._]+$")
private val INTERNATIONAL_NAME_REGEX = Regex("^[\\p{L}][\\p{L}\\p{M} .,'\\-]{1,59}$")

enum class PasswordStrength(val label: String, val score: Int) {
    WEAK("Weak", 1),
    FAIR("Fair", 2),
    STRONG("Strong", 3),
    VERY_STRONG("Very strong", 4),
}

data class PasswordEvaluation(
    val strength: PasswordStrength,
    val hasMinLength: Boolean,
    val hasUpper: Boolean,
    val hasLower: Boolean,
    val hasDigit: Boolean,
    val hasSpecial: Boolean,
    val notCompromised: Boolean,
    val error: String?,
)

object AuthValidators {
    fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.US)

    fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").lowercase(Locale.US)

    fun sanitizeUsernameInput(raw: String): String =
        raw.lowercase(Locale.US).replace(Regex("[^a-z0-9._]"), "").take(20)

    fun formatE164Phone(country: CountryCode, rawLocal: String): String {
        val digitsOnly = rawLocal.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""
        val trimmed = if (digitsOnly.startsWith("0") && digitsOnly.length > country.minLocalDigits) {
            digitsOnly.drop(1)
        } else {
            digitsOnly
        }
        return "${country.dialCode}$trimmed"
    }

    fun validateFullName(raw: String): String? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required."
            trimmed.length < 2 -> "Full name must be at least 2 characters."
            trimmed.length > 60 -> "Full name must be 60 characters or fewer."
            !INTERNATIONAL_NAME_REGEX.matches(trimmed) -> "Enter a valid name using letters, spaces, hyphens, or apostrophes."
            else -> null
        }
    }

    fun validateUsername(raw: String): String? {
        val normalized = normalizeUsername(raw)
        return when {
            normalized.isEmpty() -> "Username is required."
            normalized.length < 3 -> "Username must be at least 3 characters."
            normalized.length > 20 -> "Username must be 20 characters or fewer."
            !USERNAME_REGEX.matches(normalized) -> "Use only letters, numbers, underscores, and periods."
            normalized.startsWith(".") || normalized.endsWith(".") -> "Username cannot start or end with a period."
            normalized.contains("..") -> "Username cannot contain consecutive periods."
            normalized in RESERVED_USERNAMES -> "This username is reserved. Please pick another."
            BLOCKED_USERNAME_TERMS.any { normalized.contains(it) } -> "Please choose an appropriate username."
            else -> null
        }
    }

    fun validateEmail(raw: String): String? {
        val normalized = normalizeEmail(raw)
        return when {
            normalized.isEmpty() -> "Email address is required."
            normalized.length > 160 -> "Email address is too long."
            !EMAIL_REGEX.matches(normalized) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validateEmailOrUsername(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Enter your email address or username."
        return if (trimmed.contains("@")) {
            validateEmail(trimmed)
        } else {
            validateUsername(trimmed)
        }
    }

    fun validateOptionalPhone(country: CountryCode, rawLocal: String): String? {
        val digitsOnly = rawLocal.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return null
        val normalizedDigits = if (digitsOnly.startsWith("0") && digitsOnly.length > country.minLocalDigits) {
            digitsOnly.drop(1)
        } else {
            digitsOnly
        }
        return when {
            normalizedDigits.length < country.minLocalDigits ->
                "Enter a valid ${country.name} phone number (${country.minLocalDigits}–${country.maxLocalDigits} digits)."
            normalizedDigits.length > country.maxLocalDigits ->
                "Phone number is too long for ${country.name}."
            else -> null
        }
    }

    fun validateRequiredPhone(country: CountryCode, rawLocal: String): String? {
        if (rawLocal.filter { it.isDigit() }.isEmpty()) return "Phone number is required."
        return validateOptionalPhone(country, rawLocal)
    }

    fun calculateAgeYears(dobUtcMillis: Long, nowUtcMillis: Long = System.currentTimeMillis()): Int {
        val utc = TimeZone.getTimeZone("UTC")
        val dob = Calendar.getInstance(utc).apply { timeInMillis = dobUtcMillis }
        val now = Calendar.getInstance(utc).apply { timeInMillis = nowUtcMillis }
        var age = now.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val dobMonth = dob.get(Calendar.MONTH)
        if (nowMonth < dobMonth || (nowMonth == dobMonth && now.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))) {
            age--
        }
        return age
    }

    fun formatDobIso(dobUtcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = dobUtcMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun validateDateOfBirth(
        dobUtcMillis: Long?,
        nowUtcMillis: Long = System.currentTimeMillis(),
        minAgeYears: Int = 13,
    ): String? {
        if (dobUtcMillis == null) return "Date of birth is required."
        if (dobUtcMillis > nowUtcMillis) return "Date of birth cannot be in the future."
        val age = calculateAgeYears(dobUtcMillis, nowUtcMillis)
        return when {
            age > 120 -> "Please select a valid date of birth."
            age < minAgeYears -> "You must be at least $minAgeYears years old to join KINO."
            else -> null
        }
    }

    fun evaluatePassword(password: String): PasswordEvaluation {
        val hasMinLength = password.length >= 8
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }
        val notCompromised = password.lowercase(Locale.US) !in COMMON_COMPROMISED_PASSWORDS &&
            password.isNotEmpty()

        val metCount = listOf(hasMinLength, hasUpper, hasLower, hasDigit, hasSpecial).count { it }
        val strength = when {
            !notCompromised -> PasswordStrength.WEAK
            password.length >= 12 && metCount == 5 -> PasswordStrength.VERY_STRONG
            metCount == 5 -> PasswordStrength.STRONG
            metCount >= 3 && hasMinLength -> PasswordStrength.FAIR
            else -> PasswordStrength.WEAK
        }

        val error = when {
            password.isEmpty() -> "Password is required."
            !hasMinLength -> "Password must be at least 8 characters."
            !notCompromised -> "This password is too common. Choose a more unique one."
            !hasUpper -> "Add at least one uppercase letter."
            !hasLower -> "Add at least one lowercase letter."
            !hasDigit -> "Add at least one number."
            !hasSpecial -> "Add at least one special character (e.g. !@#\$%)."
            else -> null
        }

        return PasswordEvaluation(
            strength = strength,
            hasMinLength = hasMinLength,
            hasUpper = hasUpper,
            hasLower = hasLower,
            hasDigit = hasDigit,
            hasSpecial = hasSpecial,
            notCompromised = notCompromised,
            error = error,
        )
    }

    fun validateConfirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Please confirm your password."
        password != confirm -> "Passwords do not match."
        else -> null
    }

    /**
     * Maps Firebase exceptions to clear, user-friendly, non-enumerating messages.
     * Never returns raw internal Firebase error codes.
     */
    fun mapAuthErrorMessage(throwable: Throwable?): String {
        if (throwable == null) return "Something went wrong. Please try again."
        return when (throwable) {
            is FirebaseNetworkException -> "No internet connection. Check your network and try again."
            is FirebaseTooManyRequestsException -> "Too many attempts right now. Please wait a moment and try again."
            is FirebaseAuthRecentLoginRequiredException -> "For your security, please sign in again before completing this action."
            is FirebaseAuthUserCollisionException -> "An account with this identity already exists. Try logging in with your linked provider."
            is FirebaseAuthInvalidUserException -> "We couldn't complete this request with the provided details. Please check your input or use Google Sign-In."
            is FirebaseAuthInvalidCredentialsException -> "The credentials or verification code couldn't be verified. Please double-check and try again."
            is FirebaseAuthException -> when (throwable.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "This sign-in method isn't enabled in Firebase Console yet. Continue with Google Sign-In for instant access."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Contact KINO support for help."
                "ERROR_SESSION_EXPIRED" ->
                    "That verification code has expired. Request a new code and try again."
                "ERROR_MISSING_PHONE_NUMBER", "ERROR_INVALID_PHONE_NUMBER" ->
                    "Please enter a valid international phone number including country code."
                "ERROR_QUOTA_EXCEEDED" ->
                    "SMS verification quota is temporarily reached. Please try again later."
                else -> "Unable to complete authentication right now. Please try again."
            }
            else -> "Unable to complete your request. Please check your connection and try again."
        }
    }
}

/**
 * Client-side progressive rate limiter for repeated auth attempts.
 */
class AuthRateLimiter {
    private var failures: Int = 0
    private var lockedUntilMillis: Long = 0L

    fun remainingCooldownSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val remainingMs = lockedUntilMillis - nowMillis
        return if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
    }

    fun recordFailure(nowMillis: Long = System.currentTimeMillis()): Int {
        failures++
        val cooldownSec = when {
            failures >= 10 -> 180
            failures >= 7 -> 60
            failures >= 5 -> 30
            else -> 0
        }
        if (cooldownSec > 0) {
            lockedUntilMillis = nowMillis + cooldownSec * 1000L
        }
        return cooldownSec
    }

    fun reset() {
        failures = 0
        lockedUntilMillis = 0L
    }
}
