package com.bekaryab.qadamevents.domain.repository

/**
 * Thin analytics abstraction so ViewModels and navigation do not depend on a
 * concrete analytics SDK and never log personally identifiable information.
 */
interface AnalyticsRepository {

    /** Records a screen view using a stable, lowercase screen name. */
    fun logScreenView(screenName: String)

    /**
     * Records a custom product event.
     *
     * Supported parameter values are String, Int, Long, Float, Double, and
     * Boolean; other values are stringified. Do not pass emails, uids, or
     * other user identifiers.
     */
    fun logEvent(name: String, params: Map<String, Any?> = emptyMap())
}

/** Canonical screen names used by [AnalyticsRepository.logScreenView]. */
object AnalyticsScreens {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CREATE = "create"
    const val EXPLORE = "explore"
    const val REELS = "reels"
    const val PROFILE = "profile"
}
