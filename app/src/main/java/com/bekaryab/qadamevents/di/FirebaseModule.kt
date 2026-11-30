package com.bekaryab.qadamevents.di

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import org.koin.dsl.module

val firebaseModule = module {

    // Firebase Authentication
    single<FirebaseAuth> {
        FirebaseAuth.getInstance()
    }

    // Cloud Firestore
    single<FirebaseFirestore> {
        FirebaseFirestore.getInstance()
    }

    // Firebase Cloud Messaging
    single<FirebaseMessaging> {
        FirebaseMessaging.getInstance()
    }

    // Firebase Analytics
    single<FirebaseAnalytics> {
        FirebaseAnalytics.getInstance(get<Context>())
    }
}