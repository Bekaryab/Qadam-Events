package com.bekaryab.qadamevents.data.model

import com.google.firebase.firestore.DocumentId

/**
 * Firestore transport model for an event document stored at
 * `users/{uid}/events/{eventId}`.
 *
 * Every field has a default so documents written by older versions (or with
 * sparse data) still deserialize. The [id] is populated by Firestore from the
 * document id via [DocumentId] and is never written into the document body.
 */
data class EventDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val location: String = "",
    val time: String = "",
    val dateBadge: String = "",
    val isUpcoming: Boolean = true,
    val description: String = "",
    val category: String = "Other",
    val coverImageUri: String? = null,
    val ownerUid: String? = null,
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val isArchived: Boolean = false
) {
    /**
     * Firestore's deserializer requires a public no-arg constructor; Kotlin's
     * default arguments alone do not emit one on the JVM.
     */
    constructor() : this(id = "")
}
