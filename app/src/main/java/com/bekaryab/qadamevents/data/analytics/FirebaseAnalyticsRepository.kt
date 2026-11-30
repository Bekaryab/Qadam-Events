package com.bekaryab.qadamevents.data.analytics

import android.os.Bundle
import com.bekaryab.qadamevents.domain.repository.AnalyticsRepository
import com.google.firebase.analytics.FirebaseAnalytics

/** Firebase Analytics implementation of [AnalyticsRepository]. */
class FirebaseAnalyticsRepository(
    private val analytics: FirebaseAnalytics
) : AnalyticsRepository {

    override fun logScreenView(screenName: String) {
        analytics.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            }
        )
    }

    override fun logEvent(name: String, params: Map<String, Any?>) {
        analytics.logEvent(name, params.toBundle())
    }

    private fun Map<String, Any?>.toBundle(): Bundle = Bundle().apply {
        forEach { (key, value) ->
            when (value) {
                null -> Unit
                is String -> putString(key, value)
                is Int -> putInt(key, value)
                is Long -> putLong(key, value)
                is Float -> putFloat(key, value)
                is Double -> putDouble(key, value)
                is Boolean -> putBoolean(key, value)
                else -> putString(key, value.toString())
            }
        }
    }
}
