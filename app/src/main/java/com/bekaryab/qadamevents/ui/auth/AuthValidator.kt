package com.bekaryab.qadamevents.ui.auth

/**
 * Pure-JVM credential validation shared by the Login and Register ViewModels.
 * Keeping it free of Android APIs makes the rules directly unit-testable.
 */
object AuthValidator {

    const val REQUIRED_DOMAIN = "@kbtu.kz"
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$"
    )

    fun emailError(email: String): String? {
        val normalized = email.trim()
        return when {
            normalized.isEmpty() -> "Enter your email"
            !EMAIL_REGEX.matches(normalized) -> "Enter a valid email address"
            !normalized.endsWith(REQUIRED_DOMAIN, ignoreCase = true) ->
                "Use a @kbtu.kz email address"
            else -> null
        }
    }

    fun passwordError(password: String): String? = when {
        password.isEmpty() -> "Enter your password"
        password.length < MIN_PASSWORD_LENGTH ->
            "Password must be at least $MIN_PASSWORD_LENGTH characters"
        else -> null
    }

    fun confirmPasswordError(password: String, confirmation: String): String? =
        if (password != confirmation) "Passwords do not match" else null
}
