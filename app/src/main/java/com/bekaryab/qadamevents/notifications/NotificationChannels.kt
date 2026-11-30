package com.bekaryab.qadamevents.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** Creates the notification channels used by Qadam Events. */
object NotificationChannels {

    const val DEFAULT_CHANNEL_ID = "qadam_events_default"

    fun ensureDefaultChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            DEFAULT_CHANNEL_ID,
            "Qadam Events",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Event updates, reminders, and announcements"
        }
        manager.createNotificationChannel(channel)
    }
}
