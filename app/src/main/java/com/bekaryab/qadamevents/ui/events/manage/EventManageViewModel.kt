package com.bekaryab.qadamevents.ui.events.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.domain.repository.AnalyticsRepository
import com.bekaryab.qadamevents.domain.repository.EventRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManageUiState(
    val errorMessage: String? = null,
    val notice: String? = null
)

/**
 * Owns archive/restore/delete business operations. The caller passes the event
 * it is acting on, so operations do not race the live Firestore snapshot.
 * Every mutating call verifies the caller's expected owner UID against the
 * event's owner, so one user's actions can never touch another user's events.
 */
class EventManageViewModel(
    private val eventRepository: EventRepository,
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageUiState())
    val uiState = _uiState.asStateFlow()

    fun archiveEvent(event: Event, expectedOwnerUid: String?) {
        setArchived(event, archived = true, expectedOwnerUid)
    }

    fun restoreEvent(event: Event, expectedOwnerUid: String?) {
        setArchived(event, archived = false, expectedOwnerUid)
    }

    fun deleteEvent(event: Event, expectedOwnerUid: String?) {
        if (!isOwnedBy(event.ownerUid, expectedOwnerUid)) {
            fail("You can only delete your own events")
            return
        }

        viewModelScope.launch {
            try {
                eventRepository.deleteEvent(event.id).fold(
                    onSuccess = {
                        analyticsRepository.logEvent(
                            name = "event_deleted",
                            params = mapOf("category" to event.category)
                        )
                        notify("Event deleted")
                    },
                    onFailure = { error ->
                        fail(error.message ?: "Couldn't delete the event")
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                fail("Couldn't delete the event")
            }
        }
    }

    fun consumeFeedback() {
        _uiState.update { ManageUiState() }
    }

    private fun setArchived(
        event: Event,
        archived: Boolean,
        expectedOwnerUid: String?
    ) {
        if (!isOwnedBy(event.ownerUid, expectedOwnerUid)) {
            fail("You can only manage your own events")
            return
        }

        viewModelScope.launch {
            try {
                eventRepository.setArchived(event.id, archived).fold(
                    onSuccess = { updated ->
                        analyticsRepository.logEvent(
                            name = if (archived) "event_archived" else "event_restored",
                            params = mapOf("category" to updated.category)
                        )
                        notify(if (archived) "Event archived" else "Event restored")
                    },
                    onFailure = { error ->
                        fail(error.message ?: "Operation failed")
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                fail("Operation failed")
            }
        }
    }

    private fun isOwnedBy(ownerUid: String?, expectedOwnerUid: String?): Boolean =
        ownerUid != null && ownerUid == expectedOwnerUid

    private fun notify(message: String) {
        _uiState.update { ManageUiState(notice = message) }
    }

    private fun fail(message: String) {
        _uiState.update { ManageUiState(errorMessage = message) }
    }
}
