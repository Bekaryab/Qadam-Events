package com.bekaryab.qadamevents.data.repository

import android.util.Log
import com.bekaryab.qadamevents.data.mapper.toDomain
import com.bekaryab.qadamevents.data.mapper.toDto
import com.bekaryab.qadamevents.data.model.EventDto
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.domain.repository.EventRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await

/**
 * Firestore-backed event store scoped to `users/{uid}/events/{eventId}`.
 *
 * The observable [events] stream follows Firebase Authentication: when a user
 * signs in it attaches a live snapshot listener to that user's collection and
 * when the user signs out the stream becomes empty. Because the listener is
 * re-attached for each uid, one account can never observe another account's
 * cached documents.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreEventRepository(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : EventRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val events: StateFlow<List<Event>> =
        authUidFlow()
            .flatMapLatest { uid ->
                if (uid == null) flowOf(emptyList()) else eventSnapshots(uid)
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    override val eventStream: Flow<List<Event>>
        get() = events

    override suspend fun addEvent(event: Event): Result<Event> = safeCall {
        val uid = requireUid()
        if (event.ownerUid != null && event.ownerUid != uid) {
            throw SecurityException("You can only create events for your own account")
        }

        val document = eventsCollection(uid).document(event.id)
        if (document.get().await().exists()) {
            throw IllegalStateException("Event already saved")
        }

        val owned = event.copy(ownerUid = uid)
        document.set(owned.toDto()).await()
        owned
    }

    override suspend fun updateEvent(event: Event): Result<Event> = safeCall {
        val uid = requireUid()
        val document = eventsCollection(uid).document(event.id)
        val snapshot = document.get().await()

        if (!snapshot.exists()) {
            throw NoSuchElementException("Event not found")
        }
        requireOwner(snapshot, uid)

        val owned = event.copy(ownerUid = uid)
        document.set(owned.toDto()).await()
        owned
    }

    override suspend fun deleteEvent(id: String): Result<Unit> = safeCall {
        val uid = requireUid()
        val document = eventsCollection(uid).document(id)
        val snapshot = document.get().await()

        if (!snapshot.exists()) {
            throw NoSuchElementException("Event not found")
        }
        requireOwner(snapshot, uid)

        document.delete().await()
    }

    override suspend fun setArchived(id: String, archived: Boolean): Result<Event> =
        safeCall {
            val uid = requireUid()
            val document = eventsCollection(uid).document(id)
            val snapshot = document.get().await()

            if (!snapshot.exists()) {
                throw NoSuchElementException("Event not found")
            }
            requireOwner(snapshot, uid)

            val dto = snapshot.toEventDto() ?: throw NoSuchElementException("Event not found")
            document.update("isArchived", archived).await()
            dto.copy(isArchived = archived).toDomain()
        }

    override var shouldFail: Boolean = false

    override suspend fun getEvents(): Result<List<Event>> = safeCall {
        ensureReadable()
        fetchEvents(requireUid(), activeOnly = true)
    }

    override suspend fun searchEvents(query: String): Result<List<Event>> = safeCall {
        ensureReadable()
        val events = fetchEvents(requireUid(), activeOnly = true)
        if (query.isBlank()) {
            events
        } else {
            events.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.location.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true)
            }
        }
    }

    override suspend fun getEventDetails(id: String): Result<Event> = safeCall {
        ensureReadable()
        val uid = requireUid()
        val snapshot = eventsCollection(uid).document(id).get().await()

        if (!snapshot.exists()) {
            throw NoSuchElementException("Event not found")
        }
        requireOwner(snapshot, uid)

        snapshot.toEventDto()?.toDomain()
            ?: throw NoSuchElementException("Event not found")
    }

    private fun authUidFlow(): Flow<String?> = callbackFlow {
        trySend(firebaseAuth.currentUser?.uid)
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.uid)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private fun eventSnapshots(uid: String): Flow<List<Event>> = callbackFlow {
        val registration = eventsCollection(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            val events = snapshot?.documents
                ?.mapNotNull { it.toEventDto()?.toDomain() }
                .orEmpty()
                .sortedBy { it.startMillis ?: Long.MAX_VALUE }
            trySend(events)
        }
        awaitClose { registration.remove() }
    }
        .onStart { emit(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Event snapshot listener failed", error)
            emit(emptyList())
        }

    private suspend fun fetchEvents(uid: String, activeOnly: Boolean): List<Event> =
        eventsCollection(uid)
            .get()
            .await()
            .documents
            .mapNotNull { it.toEventDto()?.toDomain() }
            .filter { !activeOnly || !it.isArchived }
            .sortedBy { it.startMillis ?: Long.MAX_VALUE }

    private fun eventsCollection(uid: String) =
        firestore.collection(USERS).document(uid).collection(EVENTS)

    private fun DocumentSnapshot.toEventDto(): EventDto? = runCatching {
        toObject(EventDto::class.java)?.copy(id = id)
    }.getOrNull()

    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("Sign in to manage events")

    private fun requireOwner(snapshot: DocumentSnapshot, uid: String) {
        val storedOwner = snapshot.getString(FIELD_OWNER_UID)
        if (storedOwner != uid) {
            throw SecurityException("You can only manage your own events")
        }
    }

    private fun ensureReadable() {
        if (shouldFail) {
            throw IOException("Simulated network failure")
        }
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    private companion object {
        const val TAG = "FirestoreEventRepo"
        const val USERS = "users"
        const val EVENTS = "events"
        const val FIELD_OWNER_UID = "ownerUid"
    }
}
