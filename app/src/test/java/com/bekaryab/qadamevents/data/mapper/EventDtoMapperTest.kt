package com.bekaryab.qadamevents.data.mapper

import com.bekaryab.qadamevents.data.model.EventDto
import com.bekaryab.qadamevents.domain.model.Event
import com.google.firebase.firestore.DocumentId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventDtoMapperTest {

    private val event = Event(
        id = "event-1",
        title = "KBTU Hackathon",
        location = "Almaty, KBTU",
        time = "25 Oct 2026 · 10:00–18:00",
        dateBadge = "25 OCT",
        isUpcoming = true,
        description = "Build something useful",
        category = "Hackathon",
        coverImageUri = "content://cover",
        ownerUid = "uid-1",
        startMillis = 1_000L,
        endMillis = 2_000L,
        isArchived = true
    )

    @Test
    fun domainRoundTripPreservesEveryField() {
        assertEquals(event, event.toDto().toDomain())
    }

    @Test
    fun dtoDefaultsMapToDomainDefaults() {
        val domain = EventDto().toDomain()

        assertEquals("", domain.id)
        assertEquals("", domain.title)
        assertTrue(domain.isUpcoming)
        assertEquals("Other", domain.category)
        assertNull(domain.coverImageUri)
        assertNull(domain.ownerUid)
        assertNull(domain.startMillis)
        assertNull(domain.endMillis)
        assertFalse(domain.isArchived)
    }

    @Test
    fun blankOptionalValuesBecomeNull() {
        val domain = EventDto(
            id = "e",
            title = "Title",
            category = "  ",
            coverImageUri = " ",
            ownerUid = ""
        ).toDomain()

        assertEquals("Other", domain.category)
        assertNull(domain.coverImageUri)
        assertNull(domain.ownerUid)
    }

    @Test
    fun documentIdAnnotationIsPresent() {
        val annotation = EventDto::class.java
            .getDeclaredField("id")
            .getAnnotation(DocumentId::class.java)

        assertNotNull(annotation)
    }

    @Test
    fun firestoreNoArgConstructorExists() {
        assertNotNull(EventDto::class.java.getDeclaredConstructor())
    }

    @Test
    fun archivedFlagRoundTrips() {
        assertTrue(event.toDto().toDomain().isArchived)
        assertFalse(event.copy(isArchived = false).toDto().toDomain().isArchived)
    }
}
