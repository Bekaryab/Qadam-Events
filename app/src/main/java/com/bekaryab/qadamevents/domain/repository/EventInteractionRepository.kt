package com.bekaryab.qadamevents.domain.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Shared reactive store for user event interactions (bookmarks/saves and likes)
 * synchronized across Explore and Profile flows.
 */
interface EventInteractionRepository {

    val savedIds: StateFlow<Set<String>>

    val likedIds: StateFlow<Set<String>>

    fun toggleSave(eventId: String)

    fun toggleLike(eventId: String)

    fun clear()
}
