
package com.bekaryab.qadamevents.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bekaryab.qadamevents.data.local.SampleExploreEvents
import com.bekaryab.qadamevents.data.repository.InMemoryEventInteractionRepository
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.domain.repository.EventInteractionRepository
import com.bekaryab.qadamevents.domain.repository.EventRepository
import com.bekaryab.qadamevents.domain.repository.LocationRepository
import com.bekaryab.qadamevents.domain.repository.RemoteEventRepository
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** Feed tabs for the Explore category row. */
enum class ExploreFeed(val label: String) {
    FOR_YOU("For You"),
    EVENTS("Events"),
    PEOPLE("People"),
    PLACES("Places")
}

/** Interest tile; tapping one searches for its query. */
data class ExploreInterest(
    val label: String,
    val iconRes: Int,
    val background: androidx.compose.ui.graphics.Color,
    val query: String
)

/** Single day cell in the horizontal calendar strip. */
data class CalendarDayUi(
    val dayStartMillis: Long,
    val weekdayInitial: String,
    val dayNumber: String,
    val isToday: Boolean,
    val hasEvents: Boolean
)

/** Month option displayed in the calendar month picker. */
data class MonthOption(
    val monthStartMillis: Long,
    val label: String
)

class ExploreViewModel(
    private val eventRepository: EventRepository,
    private val remoteEventRepository: RemoteEventRepository,
    private val locationRepository: LocationRepository? = null,
    private val interactionRepository: EventInteractionRepository = InMemoryEventInteractionRepository()
) : ViewModel() {

    // Search state
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // Selected feed
    private val _feed = MutableStateFlow(ExploreFeed.FOR_YOU)
    val feed: StateFlow<ExploreFeed> = _feed.asStateFlow()

    // Category filter
    private val _category = MutableStateFlow<String?>(null)
    val category: StateFlow<String?> = _category.asStateFlow()

    // Calendar date strip state
    private val _displayedMonthStart = MutableStateFlow(startOfCurrentMonthMillis())
    val displayedMonthStart: StateFlow<Long> = _displayedMonthStart.asStateFlow()

    private val _selectedDateMillis = MutableStateFlow<Long?>(null)
    val selectedDateMillis: StateFlow<Long?> = _selectedDateMillis.asStateFlow()

    val availableMonths: List<MonthOption> = buildMonthOptions(count = 6)

    // Bookmarks (shared across Explore & Profile)
    val bookmarkedIds: StateFlow<Set<String>> = interactionRepository.savedIds

    // Location state
    private val _locationUiState =
        MutableStateFlow<ExploreLocationUiState>(
            ExploreLocationUiState.Idle
        )

    val locationUiState: StateFlow<ExploreLocationUiState> =
        _locationUiState.asStateFlow()

    // Community posts state
    private val _communityPosts =
        MutableStateFlow<CommunityPostsUiState>(CommunityPostsUiState.Loading)

    val communityPosts: StateFlow<CommunityPostsUiState> =
        _communityPosts.asStateFlow()

    private var allCommunityPosts: List<Event> = emptyList()
    private var communityPostsRequested = false

    private val baseFilteredEvents = combine(
        eventRepository.eventStream,
        _query,
        _feed,
        _category,
        ::filterPopular
    )

    /**
     * Days for the currently displayed month, annotated with [CalendarDayUi.hasEvents]
     * derived from the active feed/category/search events.
     */
    val calendarDays: StateFlow<List<CalendarDayUi>> = combine(
        _displayedMonthStart,
        baseFilteredEvents
    ) { monthStart, events ->
        buildMonthDays(monthStart = monthStart, events = events)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildMonthDays(monthStart = _displayedMonthStart.value, events = emptyList())
    )

    /**
     * Visible events after applying optional date selection and prioritizing
     * events matching the detected city.
     */
    val popular: StateFlow<List<Event>> = combine(
        baseFilteredEvents,
        _selectedDateMillis,
        _locationUiState
    ) { events, selectedDay, locationState ->
        val dateFiltered = if (selectedDay == null) {
            events
        } else {
            val nextDay = nextDayStartMillis(selectedDay)
            events.filter { event ->
                val start = event.startMillis ?: return@filter false
                start >= selectedDay && start < nextDay
            }
        }

        val city = (locationState as? ExploreLocationUiState.Success)?.city
        if (city.isNullOrBlank()) {
            dateFiltered
        } else {
            dateFiltered.sortedByDescending { event ->
                event.location.contains(city, ignoreCase = true)
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private fun filterPopular(
        userEvents: List<Event>,
        query: String,
        feed: ExploreFeed,
        category: String?
    ): List<Event> {
        val activeUserEvents = userEvents.filterNot { it.isArchived }

        val base: List<Event> = when (feed) {
            ExploreFeed.FOR_YOU ->
                (activeUserEvents + SampleExploreEvents.popular).distinctBy { it.id }

            ExploreFeed.EVENTS ->
                activeUserEvents

            ExploreFeed.PEOPLE,
            ExploreFeed.PLACES ->
                emptyList()
        }

        val trimmedQuery = query.trim()
        val searched = if (trimmedQuery.isEmpty()) {
            base
        } else {
            base.filter {
                it.title.contains(trimmedQuery, ignoreCase = true) ||
                    it.location.contains(trimmedQuery, ignoreCase = true) ||
                    it.category.contains(trimmedQuery, ignoreCase = true)
            }
        }

        return if (category == null) {
            searched
        } else {
            searched.filter { it.category == category }
        }
    }

    /**
     * Requests the current city from LocationRepository.
     */
    fun requestCurrentCity() {
        if (_locationUiState.value is ExploreLocationUiState.Loading) {
            return
        }

        viewModelScope.launch {
            _locationUiState.value = ExploreLocationUiState.Loading

            val repository = locationRepository
            if (repository == null) {
                _locationUiState.value =
                    ExploreLocationUiState.Error("Location repository is not configured")
                return@launch
            }

            try {
                repository.getCurrentCity().fold(
                    onSuccess = { city ->
                        _locationUiState.value =
                            if (city.isNotBlank()) {
                                ExploreLocationUiState.Success(city)
                            } else {
                                ExploreLocationUiState.Error("City was not found")
                            }
                    },
                    onFailure = { error ->
                        _locationUiState.value =
                            ExploreLocationUiState.Error(
                                when (error) {
                                    is SecurityException ->
                                        "Location permission was not granted"

                                    else ->
                                        error.message ?: "Couldn't determine your city"
                                }
                            )
                    }
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _locationUiState.value =
                    ExploreLocationUiState.Error(
                        error.message ?: "Couldn't determine your city"
                    )
            }
        }
    }

    /** Removes the city filter/prioritization. */
    fun clearLocationFilter() {
        _locationUiState.value = ExploreLocationUiState.Idle
    }

    /** Toggles selection of a calendar day; tapping the active day clears it. */
    fun selectDate(dayStartMillis: Long?) {
        _selectedDateMillis.update { current ->
            if (dayStartMillis == null || current == dayStartMillis) null else dayStartMillis
        }
    }

    /** Switches the active calendar month and clears any day outside that month. */
    fun selectMonth(monthStartMillis: Long) {
        _displayedMonthStart.value = monthStartMillis
        val selected = _selectedDateMillis.value ?: return
        val nextMonth = nextMonthStartMillis(monthStartMillis)
        if (selected < monthStartMillis || selected >= nextMonth) {
            _selectedDateMillis.value = null
        }
    }

    /** Loads community posts for the first time. */
    fun loadCommunityPosts() {
        if (communityPostsRequested) return
        communityPostsRequested = true
        fetchCommunityPosts()
    }

    /** Retries loading community posts. */
    fun retryCommunityPosts() {
        communityPostsRequested = true
        fetchCommunityPosts()
    }

    private fun fetchCommunityPosts() {
        _communityPosts.value = CommunityPostsUiState.Loading

        viewModelScope.launch {
            try {
                val posts = remoteEventRepository.getEvents()
                allCommunityPosts = posts
                _communityPosts.value =
                    CommunityPostsUiState.Success(filterCommunityPosts(posts, _query.value))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                _communityPosts.value =
                    CommunityPostsUiState.Error(
                        "Couldn't reach the server. Check your connection and try again."
                    )
            } catch (error: HttpException) {
                _communityPosts.value =
                    CommunityPostsUiState.Error(
                        "Server error (${error.code()}). Please try again."
                    )
            } catch (error: Exception) {
                _communityPosts.value =
                    CommunityPostsUiState.Error(
                        error.message?.takeIf { it.isNotBlank() }
                            ?: "Couldn't load community posts. Try again."
                    )
            }
        }
    }

    private fun filterCommunityPosts(
        posts: List<Event>,
        query: String
    ): List<Event> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return posts

        return posts.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.description.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true) ||
                it.location.contains(trimmed, ignoreCase = true)
        }
    }

    private fun refreshCommunityPosts() {
        val current = _communityPosts.value
        if (current is CommunityPostsUiState.Success) {
            _communityPosts.value =
                CommunityPostsUiState.Success(
                    filterCommunityPosts(allCommunityPosts, _query.value)
                )
        }
    }

    fun setQuery(value: String) {
        _query.update { value }
        refreshCommunityPosts()
    }

    fun selectFeed(feed: ExploreFeed) {
        _feed.update { feed }
    }

    fun setCategory(category: String?) {
        _category.update { category }
    }

    /** Resets every filter, including search query and selected date. */
    fun clearFilters() {
        _category.update { null }
        _selectedDateMillis.update { null }
        _query.update { "" }
        refreshCommunityPosts()
    }

    fun toggleBookmark(id: String) {
        interactionRepository.toggleSave(id)
    }

    /** Clears all per-user state so a different account starts fresh. */
    fun resetUserState() {
        _query.value = ""
        _feed.value = ExploreFeed.FOR_YOU
        _category.value = null
        _selectedDateMillis.value = null
        _displayedMonthStart.value = startOfCurrentMonthMillis()
        interactionRepository.clear()
        _locationUiState.value = ExploreLocationUiState.Idle
        allCommunityPosts = emptyList()
        communityPostsRequested = false
        _communityPosts.value = CommunityPostsUiState.Loading
    }

    companion object {
        private val monthYearFormat = ThreadLocal.withInitial {
            SimpleDateFormat("MMMM yyyy", Locale.US)
        }

        fun formatMonthYear(monthStartMillis: Long): String =
            requireNotNull(monthYearFormat.get()).format(Date(monthStartMillis))

        private fun startOfCurrentMonthMillis(): Long =
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        private fun startOfTodayMillis(): Long =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        private fun nextDayStartMillis(dayStartMillis: Long): Long =
            Calendar.getInstance().apply {
                timeInMillis = dayStartMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis

        private fun nextMonthStartMillis(monthStartMillis: Long): Long =
            Calendar.getInstance().apply {
                timeInMillis = monthStartMillis
                add(Calendar.MONTH, 1)
            }.timeInMillis

        private fun toLocalDayStart(millis: Long): Long =
            Calendar.getInstance().apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        private fun weekdayInitialFor(calendar: Calendar): String =
            when (calendar.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "M"
                Calendar.TUESDAY -> "T"
                Calendar.WEDNESDAY -> "W"
                Calendar.THURSDAY -> "T"
                Calendar.FRIDAY -> "F"
                Calendar.SATURDAY -> "S"
                Calendar.SUNDAY -> "S"
                else -> ""
            }

        private fun buildMonthOptions(count: Int): List<MonthOption> {
            val cal = Calendar.getInstance().apply {
                timeInMillis = startOfCurrentMonthMillis()
            }
            return List(count) { index ->
                if (index > 0) cal.add(Calendar.MONTH, 1)
                val millis = cal.timeInMillis
                MonthOption(
                    monthStartMillis = millis,
                    label = formatMonthYear(millis)
                )
            }
        }

        private fun buildMonthDays(
            monthStart: Long,
            events: List<Event>
        ): List<CalendarDayUi> {
            val todayStart = startOfTodayMillis()
            val eventDays = events.mapNotNull { event ->
                event.startMillis?.let(::toLocalDayStart)
            }.toSet()

            val cal = Calendar.getInstance().apply { timeInMillis = monthStart }
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            return List(daysInMonth) { index ->
                if (index > 0) cal.add(Calendar.DAY_OF_MONTH, 1)
                val dayStart = cal.timeInMillis
                CalendarDayUi(
                    dayStartMillis = dayStart,
                    weekdayInitial = weekdayInitialFor(cal),
                    dayNumber = cal.get(Calendar.DAY_OF_MONTH).toString(),
                    isToday = dayStart == todayStart,
                    hasEvents = dayStart in eventDays
                )
            }
        }
    }
}
