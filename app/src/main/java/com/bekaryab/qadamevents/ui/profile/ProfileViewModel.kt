package com.bekaryab.qadamevents.ui.profile

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bekaryab.qadamevents.data.local.SampleExploreEvents
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.domain.repository.AuthRepository
import com.bekaryab.qadamevents.domain.repository.EventInteractionRepository
import com.bekaryab.qadamevents.domain.repository.EventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private data class ProfileMedia(
    val avatarUri: String? = null,
    val coverUri: String? = null
)

data class ProfileUiState(
    val displayName: String = "Qadam Member",
    val email: String = "",
    val currentUid: String? = null,
    val avatarUri: String? = null,
    val coverUri: String? = null,
    val myEvents: List<Event> = emptyList(),
    val savedEvents: List<Event> = emptyList(),
    val likedEvents: List<Event> = emptyList(),
    val archivedEvents: List<Event> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val likedIds: Set<String> = emptySet(),
    val stats: List<ProfileStat> = listOf(
        ProfileStat("0", "EVENTS"),
        ProfileStat("0", "SAVES"),
        ProfileStat("0", "LIKES"),
        ProfileStat("0", "ARCHIVED")
    )
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    eventRepository: EventRepository,
    private val interactionRepository: EventInteractionRepository,
    appContext: Context? = null
) : ViewModel() {

    private val prefs: SharedPreferences? = appContext?.applicationContext?.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    // Keyed by uid so switching accounts loads that account's customized photos.
    private val mediaByUid = MutableStateFlow<Map<String, ProfileMedia>>(emptyMap())

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.authState,
        eventRepository.events,
        interactionRepository.savedIds,
        interactionRepository.likedIds,
        mediaByUid
    ) { user, allEvents, savedIds, likedIds, mediaMap ->
        val uid = user?.uid
        val email = user?.email.orEmpty()
        val media = uid?.let { mediaMap[it] ?: readPersistedMedia(it) } ?: ProfileMedia()
        val activeEvents = (allEvents.filterNot { it.isArchived } + SampleExploreEvents.popular)
            .distinctBy { it.id }

        val myEvents = allEvents.filter { it.ownerUid == uid && !it.isArchived }
        val archivedEvents = allEvents.filter { it.isArchived && it.ownerUid == uid }
        val savedEvents = activeEvents.filter { it.id in savedIds }
        val likedEvents = activeEvents.filter { it.id in likedIds }

        ProfileUiState(
            displayName = formatDisplayName(email),
            email = email,
            currentUid = uid,
            avatarUri = media.avatarUri,
            coverUri = media.coverUri,
            myEvents = myEvents,
            savedEvents = savedEvents,
            likedEvents = likedEvents,
            archivedEvents = archivedEvents,
            savedIds = savedIds,
            likedIds = likedIds,
            stats = listOf(
                ProfileStat(myEvents.size.toString(), "EVENTS"),
                ProfileStat(savedEvents.size.toString(), "SAVES"),
                ProfileStat(likedEvents.size.toString(), "LIKES"),
                ProfileStat(archivedEvents.size.toString(), "ARCHIVED")
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun updateAvatarUri(uri: String?) {
        val uid = authRepository.getCurrentUser()?.uid ?: ANON_UID
        val normalized = uri?.takeIf { it.isNotBlank() }
        persistMedia(uid) { current -> current.copy(avatarUri = normalized) }
    }

    fun updateCoverUri(uri: String?) {
        val uid = authRepository.getCurrentUser()?.uid ?: ANON_UID
        val normalized = uri?.takeIf { it.isNotBlank() }
        persistMedia(uid) { current -> current.copy(coverUri = normalized) }
    }

    fun toggleSave(eventId: String) {
        interactionRepository.toggleSave(eventId)
    }

    fun toggleLike(eventId: String) {
        interactionRepository.toggleLike(eventId)
    }

    fun clearInteractions() {
        interactionRepository.clear()
    }

    private fun readPersistedMedia(uid: String): ProfileMedia {
        val store = prefs ?: return ProfileMedia()
        return ProfileMedia(
            avatarUri = store.getString(avatarKey(uid), null),
            coverUri = store.getString(coverKey(uid), null)
        )
    }

    private fun persistMedia(uid: String, transform: (ProfileMedia) -> ProfileMedia) {
        val current = mediaByUid.value[uid] ?: readPersistedMedia(uid)
        val updated = transform(current)
        prefs?.edit()?.apply {
            if (updated.avatarUri != null) putString(avatarKey(uid), updated.avatarUri)
            else remove(avatarKey(uid))
            if (updated.coverUri != null) putString(coverKey(uid), updated.coverUri)
            else remove(coverKey(uid))
            apply()
        }
        mediaByUid.update { it + (uid to updated) }
    }

    private fun formatDisplayName(email: String): String =
        email.substringBefore("@")
            .split('.', '_', '-')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercaseChar() }
            }
            .ifBlank { "Qadam Member" }

    private companion object {
        const val PREFS_NAME = "qadam_profile_media"
        const val ANON_UID = "_local"
        fun avatarKey(uid: String) = "avatar_$uid"
        fun coverKey(uid: String) = "cover_$uid"
    }
}
