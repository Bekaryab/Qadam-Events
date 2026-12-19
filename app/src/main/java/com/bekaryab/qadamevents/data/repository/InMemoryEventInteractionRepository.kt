package com.bekaryab.qadamevents.data.repository

import com.bekaryab.qadamevents.domain.repository.EventInteractionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class InMemoryEventInteractionRepository : EventInteractionRepository {

    private val _savedIds = MutableStateFlow<Set<String>>(emptySet())
    override val savedIds: StateFlow<Set<String>> = _savedIds.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    override val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    override fun toggleSave(eventId: String) {
        _savedIds.update { ids ->
            if (eventId in ids) ids - eventId else ids + eventId
        }
    }

    override fun toggleLike(eventId: String) {
        _likedIds.update { ids ->
            if (eventId in ids) ids - eventId else ids + eventId
        }
    }

    override fun clear() {
        _savedIds.value = emptySet()
        _likedIds.value = emptySet()
    }
}
