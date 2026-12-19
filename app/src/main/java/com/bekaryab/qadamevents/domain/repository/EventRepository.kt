package com.bekaryab.qadamevents.domain.repository

import com.bekaryab.qadamevents.domain.model.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface EventRepository {

    /** All stored events as an observable list. */
    val events: StateFlow<List<Event>>

    /**
     * Observable event stream. Firestore implements this as a live snapshot
     * listener scoped to the signed-in user; other implementations fall back
     * to [events].
     */
    val eventStream: Flow<List<Event>>
        get() = events

    /** Stores a new event; fails if the id already exists (no duplicates). */
    suspend fun addEvent(event: Event): Result<Event>

    /** Replaces the stored event with the same id; fails if it is missing. */
    suspend fun updateEvent(event: Event): Result<Event>

    /** Permanently removes the event with the given id; fails if missing. */
    suspend fun deleteEvent(id: String): Result<Unit>

    /** Archives or restores the event with the given id; fails if missing. */
    suspend fun setArchived(id: String, archived: Boolean): Result<Event>

    /** Returns active events for the current user. */
    suspend fun getEvents(): Result<List<Event>>

    /** Searches active events over title, location, description, category. */
    suspend fun searchEvents(query: String): Result<List<Event>>

    /** Looks up a single event by id; fails when no event has the given id. */
    suspend fun getEventDetails(id: String): Result<Event>
}
