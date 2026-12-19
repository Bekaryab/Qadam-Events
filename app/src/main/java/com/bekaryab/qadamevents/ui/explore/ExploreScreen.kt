package com.bekaryab.qadamevents.ui.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.events.components.CornerDockedDateBadge
import com.bekaryab.qadamevents.ui.events.components.EventCoverImage
import com.bekaryab.qadamevents.ui.events.components.FeatheredGlassyBottomOverlay
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamBackground
import com.bekaryab.qadamevents.ui.theme.QadamDivider
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy
import com.bekaryab.qadamevents.ui.theme.QadamPurple
import kotlinx.coroutines.launch

private val ExploreNavy = QadamNavy
private val ExploreMuted = QadamMutedText

private val HeroGradientPalettes = listOf(
    listOf(Color(0xFF5D76A8), Color(0xFF2D3C5E)),
    listOf(Color(0xFF4F877D), Color(0xFF254846)),
    listOf(Color(0xFF7B63B8), Color(0xFF3E2D6E))
)

/** Modern event discovery screen with location detection, compact chips, calendar strip, and hero cards. */
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    onOpenEvent: (Event) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val popular by viewModel.popular.collectAsStateWithLifecycle()
    val displayedMonthStart by viewModel.displayedMonthStart.collectAsStateWithLifecycle()
    val selectedDateMillis by viewModel.selectedDateMillis.collectAsStateWithLifecycle()
    val calendarDays by viewModel.calendarDays.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadCommunityPosts()
    }

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var notificationsOpen by remember { mutableStateOf(false) }
    var hasUnreadNotifications by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun soon(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QadamBackground)
            .statusBarsPadding()
    ) {
        @OptIn(ExperimentalFoundationApi::class)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                ExploreLocationHeader(
                    viewModel = viewModel,
                    query = query,
                    searchExpanded = searchExpanded || query.isNotBlank(),
                    hasUnreadNotifications = hasUnreadNotifications && popular.isNotEmpty(),
                    onQueryChange = viewModel::setQuery,
                    onSearchToggle = { searchExpanded = true },
                    onSearchCloseOrClear = {
                        if (query.isNotBlank()) {
                            viewModel.setQuery("")
                        } else {
                            searchExpanded = false
                        }
                    },
                    onNotificationClick = {
                        hasUnreadNotifications = false
                        notificationsOpen = true
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "feeds") {
                FeedPills(
                    selected = feed,
                    onSelect = viewModel::selectFeed,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            stickyHeader(key = "calendar-strip") {
                HorizontalCalendarStrip(
                    eventCount = popular.size,
                    displayedMonthStart = displayedMonthStart,
                    availableMonths = viewModel.availableMonths,
                    days = calendarDays,
                    selectedDateMillis = selectedDateMillis,
                    onSelectMonth = viewModel::selectMonth,
                    onSelectDate = viewModel::selectDate
                )
            }

            if (popular.isEmpty()) {
                item(key = "empty-events") {
                    EmptyFeed(
                        feed = feed,
                        query = query,
                        hasDateFilter = selectedDateMillis != null,
                        onClearFilters = viewModel::clearFilters,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(
                    items = popular,
                    key = { event ->
                        if (event.ownerUid != null) "user-${event.id}"
                        else "sample-${event.id}"
                    }
                ) { event ->
                    HeroEventCard(
                        event = event,
                        saved = event.id in bookmarks,
                        onBookmark = { viewModel.toggleBookmark(event.id) },
                        onOpen = { onOpenEvent(event) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (feed == ExploreFeed.FOR_YOU && selectedDateMillis == null) {
                item(key = "community-head") {
                    SectionHead(
                        title = "Community Posts",
                        onSeeAll = { soon("All community posts are coming soon") },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                when (val state = communityPosts) {
                    CommunityPostsUiState.Loading -> item(key = "community-loading") {
                        CommunityPostsLoading()
                    }

                    is CommunityPostsUiState.Error -> item(key = "community-error") {
                        CommunityPostsError(
                            message = state.message,
                            onRetry = viewModel::retryCommunityPosts,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    is CommunityPostsUiState.Success -> if (state.posts.isEmpty()) {
                        item(key = "community-empty") {
                            CommunityPostsEmpty(
                                query = query,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(state.posts, key = { "post-${it.id}" }) { post ->
                            CommunityPostCard(
                                post = post,
                                saved = post.id in bookmarks,
                                onBookmark = { viewModel.toggleBookmark(post.id) },
                                onOpen = { onOpenEvent(post) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
        )
    }

    if (notificationsOpen) {
        ExploreNotificationsDialog(
            events = popular.take(4),
            onDismiss = { notificationsOpen = false },
            onOpenEvent = { event ->
                notificationsOpen = false
                onOpenEvent(event)
            }
        )
    }
}

@Composable
private fun ExploreNotificationsDialog(
    events: List<Event>,
    onDismiss: () -> Unit,
    onOpenEvent: (Event) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_notifications),
                    contentDescription = null,
                    tint = QadamPurple,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Notifications",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ExploreNavy
                )
            }
        },
        text = {
            if (events.isEmpty()) {
                Text(
                    text = "You're all caught up. New event reminders and updates will appear here.",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = ExploreMuted
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    events.forEachIndexed { index, event ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenEvent(event) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = event.title,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = ExploreNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${event.time} · ${event.location}",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.5.sp,
                                color = ExploreMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (index < events.lastIndex) {
                            HorizontalDivider(color = QadamDivider.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = QadamPurple
                )
            }
        }
    )
}

@Composable
private fun FeedPills(
    selected: ExploreFeed,
    onSelect: (ExploreFeed) -> Unit,
    modifier: Modifier = Modifier
) {
    // Original collapsing feed strip: tapping a pill glides it to the left
    // edge, slides unselected pills out to the right, and reveals the ×
    // restore button in lockstep, paired with tactile press scaling & glow.
    var collapsed by rememberSaveable { mutableStateOf(false) }
    val options = ExploreFeed.entries
    val selectedIndex = options.indexOf(selected)
    val collapseFraction by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "feed-collapse"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val gap = 8.dp
        val pillW = (maxWidth - gap * 3f) / 4f
        val pitch = pillW + gap
        val density = LocalDensity.current
        val pitchPx = with(density) { pitch.toPx() }
        val rowPx = with(density) { maxWidth.toPx() }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option == selected
                val travelPx = when {
                    isSelected -> -(index * pitchPx)
                    else -> rowPx - index * pitchPx
                }
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "feed-pill-scale"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) QadamPurple else Color.White,
                    animationSpec = tween(durationMillis = 220),
                    label = "feed-pill-bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else ExploreNavy,
                    animationSpec = tween(durationMillis = 220),
                    label = "feed-pill-fg"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .graphicsLayer {
                            translationX = travelPx * collapseFraction
                            alpha = if (isSelected) 1f else 1f - collapseFraction
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = !collapsed || isSelected,
                            onClick = {
                                onSelect(option)
                                collapsed = true
                            }
                        )
                        .padding(vertical = 6.dp)
                ) {
                    val pillShape = RoundedCornerShape(50)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(pillShape)
                            .background(bgColor)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    Color.White.copy(alpha = 0.25f)
                                } else {
                                    Color.Black.copy(alpha = 0.06f)
                                },
                                shape = pillShape
                            )
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = option.label,
                            fontFamily = AlumniSansSc,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val selectedSlotCenterX = pitch * (selectedIndex.toFloat() + 0.5f)
        val collapsedX = pillW + gap + 24.dp
        val closeCenterX =
            selectedSlotCenterX * (1f - collapseFraction) + collapsedX * collapseFraction
        Box(
            modifier = Modifier.matchParentSize(),
            contentAlignment = Alignment.CenterStart
        ) {
            AnimatedVisibility(
                visible = collapsed,
                enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.6f, animationSpec = tween(250)),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.6f, animationSpec = tween(200)),
                modifier = Modifier.offset(x = closeCenterX - 24.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = { collapsed = false })
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
                    ) {
                        Text(
                            text = "×",
                            fontFamily = AlumniSansSc,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            lineHeight = 18.sp,
                            color = ExploreNavy,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalCalendarStrip(
    eventCount: Int,
    displayedMonthStart: Long,
    availableMonths: List<MonthOption>,
    days: List<CalendarDayUi>,
    selectedDateMillis: Long?,
    onSelectMonth: (Long) -> Unit,
    onSelectDate: (Long?) -> Unit
) {
    var monthMenuOpen by remember { mutableStateOf(false) }
    val dayListState = rememberLazyListState()

    LaunchedEffect(displayedMonthStart, days) {
        val todayIndex = days.indexOfFirst { it.isToday }
        val firstEventIndex = days.indexOfFirst { it.hasEvents }
        val target = when {
            todayIndex >= 0 -> (todayIndex - 1).coerceAtLeast(0)
            firstEventIndex >= 0 -> (firstEventIndex - 1).coerceAtLeast(0)
            else -> 0
        }
        dayListState.scrollToItem(target)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(QadamBackground)
            .padding(top = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (eventCount == 1) "1 Event" else "$eventCount Events",
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    color = ExploreNavy,
                    maxLines = 1
                )

                if (selectedDateMillis != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectDate(null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Show all dates",
                            fontFamily = AlumniSansSc,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            color = QadamPurple
                        )
                    }
                }
            }

            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { monthMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = ExploreViewModel.formatMonthYear(displayedMonthStart),
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = ExploreNavy,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_expand_more),
                        contentDescription = "Select month",
                        tint = ExploreMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = monthMenuOpen,
                    onDismissRequest = { monthMenuOpen = false }
                ) {
                    availableMonths.forEach { month ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = month.label,
                                    fontFamily = AlumniSansSc,
                                    fontWeight = if (month.monthStartMillis == displayedMonthStart) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    fontSize = 15.sp,
                                    color = if (month.monthStartMillis == displayedMonthStart) {
                                        QadamPurple
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            },
                            onClick = {
                                monthMenuOpen = false
                                onSelectMonth(month.monthStartMillis)
                            }
                        )
                    }
                }
            }
        }

        LazyRow(
            state = dayListState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(days, key = { it.dayStartMillis }) { day ->
                CalendarDayCell(
                    day = day,
                    selected = day.dayStartMillis == selectedDateMillis,
                    onClick = { onSelectDate(day.dayStartMillis) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = QadamDivider.copy(alpha = 0.45f))
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDayUi,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(48.dp)
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = day.weekdayInitial,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            color = when {
                selected -> ExploreNavy
                day.isToday -> QadamPurple
                else -> ExploreMuted
            },
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected -> ExploreNavy
                        day.isToday -> QadamPurple.copy(alpha = 0.14f)
                        day.hasEvents -> Color.White
                        else -> Color.Transparent
                    }
                )
        ) {
            Text(
                text = day.dayNumber,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = when {
                    selected -> Color.White
                    day.isToday -> QadamPurple
                    else -> ExploreNavy
                },
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected && day.hasEvents -> ExploreNavy
                        day.hasEvents -> QadamPurple
                        else -> Color.Transparent
                    }
                )
        )
    }
}

@Composable
private fun HeroEventCard(
    event: Event,
    saved: Boolean,
    onBookmark: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = HeroGradientPalettes[event.id.hashCode().mod(HeroGradientPalettes.size)]
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                spotColor = Color(0xFF1B202D).copy(alpha = 0.18f),
                ambientColor = Color(0xFF1B202D).copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(palette))
            .clickable(onClick = onOpen)
    ) {
        // Full-bleed cover image filling the card.
        EventCoverImage(
            uriString = event.coverImageUri,
            contentDescription = event.title,
            modifier = Modifier.fillMaxSize(),
            fallback = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_events),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.size(64.dp)
                )
            }
        )

        // Bottom ~45% velvety matte dark charcoal-navy (#1B202D) frosted fade.
        FeatheredGlassyBottomOverlay(
            coverImageUri = event.coverImageUri,
            fadeStartFraction = 0.36f,
            blurRadius = 18.dp
        )

        if (event.dateBadge.isNotBlank()) {
            CornerDockedDateBadge(
                dateBadge = event.dateBadge,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        if (event.category.isNotBlank()) {
            CornerDockedCategoryBadge(
                category = event.category,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_place),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = event.location,
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = event.time,
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onBookmark,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (saved) R.drawable.ic_bookmark
                            else R.drawable.ic_bookmark_outline
                        ),
                        contentDescription = if (saved) "Remove bookmark" else "Bookmark event",
                        tint = if (saved) QadamPurple else ExploreNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CornerDockedCategoryBadge(
    category: String,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(bottomStart = 18.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(badgeShape)
            .background(Color.White, badgeShape)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = category,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.5.sp,
            color = QadamPurple,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHead(
    title: String,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            color = ExploreNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(
                text = "See all",
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = QadamPurple,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CommunityPostsLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = QadamPurple,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun CommunityPostsError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = ExploreMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = QadamPurple)
        ) {
            Text(
                text = "Retry",
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun CommunityPostsEmpty(
    query: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (query.isBlank()) {
                "No community posts yet"
            } else {
                "No posts match “$query”"
            },
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = ExploreMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: Event,
    saved: Boolean,
    onBookmark: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.title,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = ExploreNavy,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (post.description.isNotBlank()) {
                Text(
                    text = post.description,
                    fontFamily = AlumniSansSc,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    color = ExploreMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFFF0EDF9), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = post.category,
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        color = QadamPurple,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(id = R.drawable.ic_place),
                    contentDescription = null,
                    tint = ExploreMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = post.location,
                    fontFamily = AlumniSansSc,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = ExploreMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = post.time,
                fontFamily = AlumniSansSc,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = ExploreMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onBookmark,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (saved) R.drawable.ic_bookmark
                    else R.drawable.ic_bookmark_outline
                ),
                contentDescription = if (saved) "Remove saved post" else "Save post",
                tint = if (saved) QadamPurple else ExploreMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun EmptyFeed(
    feed: ExploreFeed,
    query: String,
    hasDateFilter: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.70f))
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_schedule),
            contentDescription = null,
            tint = ExploreMuted,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when {
                query.isNotBlank() -> "No events match “$query”"
                hasDateFilter -> "No events scheduled for this date"
                feed == ExploreFeed.PEOPLE -> "No people to show yet"
                feed == ExploreFeed.PLACES -> "No places to show yet"
                else -> "No events yet"
            },
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = ExploreMuted,
            textAlign = TextAlign.Center
        )
        if (hasDateFilter || query.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onClearFilters,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Reset filters",
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = QadamPurple
                )
            }
        }
    }
}
