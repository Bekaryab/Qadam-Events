package com.bekaryab.qadamevents.data.local

import com.bekaryab.qadamevents.domain.model.Event
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Local demo events shared by Explore discovery. Dates are anchored relative to
 * the current local day so the horizontal calendar strip highlights upcoming
 * events out of the box.
 */
object SampleExploreEvents {

    private fun eventDayMillis(daysAhead: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun formattedTime(startMillis: Long, endHour: Int, endMinute: Int): String {
        val dateText = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(startMillis))
        val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val startTime = "%02d:%02d".format(
            Locale.US,
            startCal.get(Calendar.HOUR_OF_DAY),
            startCal.get(Calendar.MINUTE)
        )
        val endTime = "%02d:%02d".format(Locale.US, endHour, endMinute)
        return "$dateText · $startTime–$endTime"
    }

    private fun formattedBadge(startMillis: Long): String =
        SimpleDateFormat("dd MMM", Locale.US).format(Date(startMillis)).uppercase(Locale.US)

    private val techStart = eventDayMillis(daysAhead = 0, hour = 10, minute = 0)
    private val hackStart = eventDayMillis(daysAhead = 2, hour = 10, minute = 0)
    private val designStart = eventDayMillis(daysAhead = 4, hour = 18, minute = 0)
    private val mobileStart = eventDayMillis(daysAhead = 7, hour = 12, minute = 0)

    val featured = Event(
        id = "demo-qadam-tech-conference",
        title = "Qadam Tech Conference",
        location = "Almaty, KBTU",
        time = formattedTime(techStart, 18, 0),
        dateBadge = formattedBadge(techStart),
        isUpcoming = true,
        description = "Flagship Qadam technology gathering with engineering talks and networking.",
        category = "Conference",
        ownerUid = null,
        startMillis = techStart,
        endMillis = eventDayMillis(daysAhead = 0, hour = 18, minute = 0)
    )

    val popular: List<Event> = listOf(
        featured,
        Event(
            id = "demo-student-hackathon",
            title = "Student Hackathon 2026",
            location = "Almaty, SmArt.Point",
            time = formattedTime(hackStart, 20, 0),
            dateBadge = formattedBadge(hackStart),
            isUpcoming = true,
            description = "48-hour student hackathon building real campus products.",
            category = "Hackathon",
            ownerUid = null,
            startMillis = hackStart,
            endMillis = eventDayMillis(daysAhead = 2, hour = 20, minute = 0)
        ),
        Event(
            id = "demo-design-meetup",
            title = "Product Design Meetup",
            location = "Almaty, Most Hub",
            time = formattedTime(designStart, 20, 0),
            dateBadge = formattedBadge(designStart),
            isUpcoming = true,
            description = "Monthly product design meetup covering Material 3 and mobile systems.",
            category = "Meetup",
            ownerUid = null,
            startMillis = designStart,
            endMillis = eventDayMillis(daysAhead = 4, hour = 20, minute = 0)
        ),
        Event(
            id = "demo-mobile-dev-workshop",
            title = "Jetpack Compose Workshop",
            location = "Astana Hub, Astana",
            time = formattedTime(mobileStart, 15, 0),
            dateBadge = formattedBadge(mobileStart),
            isUpcoming = true,
            description = "Hands-on Jetpack Compose and Firebase architecture workshop.",
            category = "Workshop",
            ownerUid = null,
            startMillis = mobileStart,
            endMillis = eventDayMillis(daysAhead = 7, hour = 15, minute = 0)
        )
    )
}
