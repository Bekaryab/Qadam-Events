package com.bekaryab.qadamevents.ui.auth

import com.google.firebase.auth.FirebaseAuthException

internal fun Throwable.toAuthErrorMessage(): String {
    val code = (this as? FirebaseAuthException)?.errorCode

    return when (code) {
        "ERROR_INVALID_EMAIL" ->
            "Enter a valid email address"

        "ERROR_MISSING_EMAIL" ->
            "Enter your email"

        "ERROR_EMAIL_ALREADY_IN_USE" ->
            "An account already exists with this email"

        "ERROR_WEAK_PASSWORD" ->
            "Password must be at least 6 characters"

        "ERROR_USER_NOT_FOUND",
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "INVALID_LOGIN_CREDENTIALS" ->
            "Incorrect email or password"

        "ERROR_USER_DISABLED" ->
            "This account has been disabled"

        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/password sign-in is not enabled"

        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error. Check your connection and try again"

        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Try again later"

        else ->
            "Something went wrong. Check your connection and try again"
    }
}
