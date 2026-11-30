package com.bekaryab.qadamevents.data.mapper

import com.bekaryab.qadamevents.data.model.EventDto
import com.bekaryab.qadamevents.domain.model.Event

/** Maps a Firestore transport model to the app's domain event. */
fun EventDto.toDomain(): Event = Event(
    id = id,
    title = title,
    location = location,
    time = time,
    dateBadge = dateBadge,
    isUpcoming = isUpcoming,
    description = description,
    category = category.ifBlank { "Other" },
    coverImageUri = coverImageUri?.takeIf { it.isNotBlank() },
    ownerUid = ownerUid?.takeIf { it.isNotBlank() },
    startMillis = startMillis,
    endMillis = endMillis,
    isArchived = isArchived
)

/** Maps a domain event to the shape persisted in Firestore. */
fun Event.toDto(): EventDto = EventDto(
    id = id,
    title = title,
    location = location,
    time = time,
    dateBadge = dateBadge,
    isUpcoming = isUpcoming,
    description = description,
    category = category,
    coverImageUri = coverImageUri,
    ownerUid = ownerUid,
    startMillis = startMillis,
    endMillis = endMillis,
    isArchived = isArchived
)
