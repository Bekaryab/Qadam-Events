package com.bekaryab.qadamevents.ui.profile

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.auth.SubmitButton
import com.bekaryab.qadamevents.ui.events.components.CardAction
import com.bekaryab.qadamevents.ui.events.components.EventCoverImage
import com.bekaryab.qadamevents.ui.events.components.EventsEmptyState
import com.bekaryab.qadamevents.ui.events.components.EventsGrid
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamBackground
import com.bekaryab.qadamevents.ui.theme.QadamDivider
import com.bekaryab.qadamevents.ui.theme.QadamError
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy
import com.bekaryab.qadamevents.ui.theme.QadamPurple
import com.bekaryab.qadamevents.ui.theme.QadamWarmCardBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ProfileNavy = QadamNavy
private val ProfileGrayBlue = QadamMutedText
private val ProfileDivider = QadamDivider
private val LavenderText = QadamPurple
private val AvatarPlaceholder = Color(0xFFC7E3EC)
private val AvatarIconTint = Color(0xFF47637E)
private val ExpandedAvatarSize = 96.dp
private val CollapsedAvatarSize = 38.dp
private val LowerHeaderExpandedHeight = 160.dp

data class ProfileStat(
    val value: String,
    val label: String
)

private data class EdgeColors(
    val top: Color = QadamBackground,
    val bottom: Color = QadamBackground
)

@Composable
private fun CoverBannerLayer(
    coverUri: String?,
    coverHeight: Dp,
    modifier: Modifier = Modifier
) {
    // Layer 1: Fixed stationary background cover (never scrolls, shrinks, or gets covered).
    // Uses a clean DstIn alpha fade + translucent ice-glass sheen instead of blur so
    // the cover photo stays crisp and dissolves cleanly into QadamBackground.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(coverHeight)
            .clipToBounds()
            .background(QadamBackground)
    ) {
        if (!coverUri.isNullOrBlank()) {
            EventCoverImage(
                uriString = coverUri,
                contentDescription = "Profile cover banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Black.copy(alpha = 0.28f),
                                0.09f to Color.Black.copy(alpha = 0.78f),
                                0.19f to Color.Black,
                                0.56f to Color.Black,
                                0.68f to Color.Black.copy(alpha = 0.80f),
                                0.80f to Color.Black.copy(alpha = 0.44f),
                                0.90f to Color.Black.copy(alpha = 0.14f),
                                0.98f to Color.Transparent,
                                1.00f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )

            // Clean luminance dissolve directly into light ice-blue QadamBackground (#DDF3F5).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.54f to Color.Transparent,
                            0.68f to QadamBackground.copy(alpha = 0.35f),
                            0.84f to QadamBackground.copy(alpha = 0.85f),
                            1.00f to QadamBackground
                        )
                    )
            )

            // Soft, bright translucent white/ice glass sheen across the transition zone.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.50f to Color.Transparent,
                            0.66f to Color.White.copy(alpha = 0.18f),
                            0.78f to Color.White.copy(alpha = 0.22f),
                            0.92f to Color.White.copy(alpha = 0.08f),
                            1.00f to Color.Transparent
                        )
                    )
            )

            // Razor-thin specular glass highlight line near the lower transition rim.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .background(
                        Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.25f to Color.White.copy(alpha = 0.30f),
                            0.50f to Color.White.copy(alpha = 0.45f),
                            0.75f to Color.White.copy(alpha = 0.30f),
                            1.00f to Color.Transparent
                        )
                    )
            )
        }
    }
}

@Composable
private fun AvatarImage(
    avatarUri: String?,
    avatarSize: Dp,
    borderWidth: Dp,
    editBadgeAlpha: Float,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(avatarSize)
            .semantics {
                contentDescription = "Change profile or cover photo"
                role = Role.Button
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(AvatarPlaceholder, CircleShape)
                .border(borderWidth, Color.White, CircleShape)
                .border(1.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
                .clickable(onClick = onClick)
        ) {
            EventCoverImage(
                uriString = avatarUri,
                contentDescription = "Profile avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                fallback = {
                    Icon(
                        painter = painterResource(id = R.drawable.tab_profile_person),
                        contentDescription = null,
                        tint = AvatarIconTint,
                        modifier = Modifier.size(avatarSize * 0.48f)
                    )
                }
            )
        }

        if (editBadgeAlpha > 0.02f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.BottomEnd)
                    .graphicsLayer { alpha = editBadgeAlpha }
                    .clip(CircleShape)
                    .background(LavenderText, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .clickable(onClick = onClick)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_pencil),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StatsRow(
    stats: List<ProfileStat>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stats.forEachIndexed { index, stat ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .width(1.dp)
                        .background(ProfileDivider.copy(alpha = 0.85f))
                )
            }
            StatItem(
                value = stat.value,
                label = stat.label,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            color = ProfileNavy,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.3.sp,
            color = ProfileGrayBlue,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuButton(
    onClick: () -> Unit,
    tint: Color = ProfileNavy,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                contentDescription = "Open menu"
                role = Role.Button
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        val lineWidth = 24.dp.toPx()
        val totalHeight = 20.dp.toPx()
        val thickness = 2.5.dp.toPx()
        val startX = (size.width - lineWidth) / 2f
        for (i in 0..2) {
            val centerY = totalHeight * (1f + 2f * i) / 6f
            drawLine(
                color = tint,
                start = Offset(startX, centerY),
                end = Offset(startX + lineWidth, centerY),
                strokeWidth = thickness,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Full Profile page with 3-layer choreography:
 * - Layer 1 (`zIndex = 0f`): Fixed top ~30% cover photo (never moves or gets covered).
 * - Layer 2 (`zIndex = 1f`): Lower scrollable viewport starting strictly at `padding(top = coverHeight)`
 *   with `clipToBounds()`, so scrolled cards disappear cleanly at the cover boundary.
 * - Layer 3 (`zIndex = 4f..5f`): Floating circular avatar, name, and email that glide
 *   smoothly into the top-left corner over the open cover photo as the lower list scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onLogout: () -> Unit,
    section: ProfileSection,
    onSectionChange: (ProfileSection) -> Unit,
    onToggleSave: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onUpdateAvatarUri: (String?) -> Unit = {},
    onUpdateCoverUri: (String?) -> Unit = {},
    onOpenEvent: (Event) -> Unit = {},
    onCreateEvent: () -> Unit,
    onEditEvent: (Event) -> Unit,
    onArchiveEvent: (Event) -> Unit,
    onRestoreEvent: (Event) -> Unit,
    onDeleteEvent: (Event) -> Unit,
    manageNotice: String?,
    manageError: String?,
    onConsumeManageFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var photoSheetOpen by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            tryPersistUriPermission(context, uri)
            onUpdateAvatarUri(uri.toString())
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            tryPersistUriPermission(context, uri)
            onUpdateCoverUri(uri.toString())
        }
    }

    LaunchedEffect(manageNotice, manageError) {
        val message = manageError ?: manageNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeManageFeedback()
    }

    var sampledEdges by remember(state.coverUri) { mutableStateOf(EdgeColors()) }
    LaunchedEffect(state.coverUri) {
        val uriStr = state.coverUri
        sampledEdges = if (uriStr.isNullOrBlank()) {
            EdgeColors()
        } else {
            withContext(Dispatchers.IO) {
                sampleCoverEdgeColors(context, Uri.parse(uriStr))
            }
        }
    }

    val topAdaptiveColor by animateColorAsState(
        targetValue = lerpColor(sampledEdges.top, QadamBackground, 0.28f),
        animationSpec = tween(durationMillis = 350),
        label = "cover-top-edge-color"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(QadamBackground)
    ) {
        val density = LocalDensity.current
        val screenWidth = maxWidth
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val coverHeight = (maxHeight * 0.28f).coerceIn(185.dp, 236.dp)
        val maxCollapsePx = with(density) { LowerHeaderExpandedHeight.toPx() }.coerceAtLeast(1f)

        var collapseOffsetPx by rememberSaveable { mutableFloatStateOf(0f) }
        val clampedCollapsePx = collapseOffsetPx.coerceIn(0f, maxCollapsePx)
        val scrollProgress = (clampedCollapsePx / maxCollapsePx).coerceIn(0f, 1f)

        val nestedScrollConnection = remember(maxCollapsePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val deltaY = available.y
                    if (deltaY < 0f && collapseOffsetPx < maxCollapsePx) {
                        val prev = collapseOffsetPx
                        val next = (prev - deltaY).coerceIn(0f, maxCollapsePx)
                        collapseOffsetPx = next
                        return Offset(0f, prev - next)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val deltaY = available.y
                    if (deltaY > 0f && collapseOffsetPx > 0f) {
                        val prev = collapseOffsetPx
                        val next = (prev - deltaY).coerceIn(0f, maxCollapsePx)
                        collapseOffsetPx = next
                        return Offset(0f, prev - next)
                    }
                    return Offset.Zero
                }
            }
        }

        // LAYER 1 (zIndex = 0f): Fixed stationary top cover banner.
        CoverBannerLayer(
            coverUri = state.coverUri,
            coverHeight = coverHeight,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(0f)
        )

        // LAYER 2 (zIndex = 1f): Lower scrollable viewport strictly below coverHeight.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = coverHeight)
                .clipToBounds()
                .nestedScroll(nestedScrollConnection)
                .zIndex(1f)
        ) {
            val lowerSpacerHeight = lerpDp(LowerHeaderExpandedHeight, 0.dp, scrollProgress)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(lowerSpacerHeight)
                    .clipToBounds()
                    .draggable(
                        state = rememberDraggableState { deltaY ->
                            collapseOffsetPx = (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                        },
                        orientation = Orientation.Vertical
                    )
            ) {
                val statsAlpha = (1f - scrollProgress * 2.1f).coerceIn(0f, 1f)
                if (statsAlpha > 0.01f) {
                    StatsRow(
                        stats = state.stats,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .graphicsLayer { alpha = statsAlpha }
                    )
                }
            }

            ProfileSectionTabs(
                selected = section,
                onTabSelected = onSectionChange,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                when (section) {
                    ProfileSection.MY_EVENTS -> {
                        if (state.myEvents.isEmpty()) {
                            MyEventsEmptyState(
                                onCreateEvent = onCreateEvent,
                                onDragDelta = { deltaY ->
                                    collapseOffsetPx =
                                        (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                                }
                            )
                        } else {
                            EventsGrid(
                                events = state.myEvents,
                                savedIds = state.savedIds,
                                likedIds = state.likedIds,
                                onSaveToggle = onToggleSave,
                                onLikeToggle = onToggleLike,
                                onOpenDetails = { id ->
                                    state.myEvents.firstOrNull { it.id == id }?.let(onOpenEvent)
                                },
                                actions = listOf(
                                    CardAction.EDIT,
                                    CardAction.ARCHIVE,
                                    CardAction.DELETE
                                ),
                                onCardAction = { action, event ->
                                    when (action) {
                                        CardAction.EDIT -> onEditEvent(event)
                                        CardAction.ARCHIVE -> onArchiveEvent(event)
                                        CardAction.DELETE -> onDeleteEvent(event)
                                        CardAction.RESTORE -> Unit
                                    }
                                }
                            )
                        }
                    }

                    ProfileSection.SAVES -> {
                        if (state.savedEvents.isEmpty()) {
                            EmptyTabDraggableContainer(
                                onDragDelta = { deltaY ->
                                    collapseOffsetPx =
                                        (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                                }
                            ) {
                                EventsEmptyState(
                                    message = "No saved events yet",
                                    iconRes = R.drawable.ic_heart_outline
                                )
                            }
                        } else {
                            EventsGrid(
                                events = state.savedEvents,
                                savedIds = state.savedIds,
                                likedIds = state.likedIds,
                                onSaveToggle = onToggleSave,
                                onLikeToggle = onToggleLike,
                                onOpenDetails = { id ->
                                    state.savedEvents.firstOrNull { it.id == id }?.let(onOpenEvent)
                                }
                            )
                        }
                    }

                    ProfileSection.LIKES -> {
                        if (state.likedEvents.isEmpty()) {
                            EmptyTabDraggableContainer(
                                onDragDelta = { deltaY ->
                                    collapseOffsetPx =
                                        (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                                }
                            ) {
                                EventsEmptyState(
                                    message = "No liked events yet",
                                    iconRes = R.drawable.ic_thumb_up
                                )
                            }
                        } else {
                            EventsGrid(
                                events = state.likedEvents,
                                savedIds = state.savedIds,
                                likedIds = state.likedIds,
                                onSaveToggle = onToggleSave,
                                onLikeToggle = onToggleLike,
                                onOpenDetails = { id ->
                                    state.likedEvents.firstOrNull { it.id == id }?.let(onOpenEvent)
                                }
                            )
                        }
                    }

                    ProfileSection.ARCHIVED -> {
                        if (state.archivedEvents.isEmpty()) {
                            EmptyTabDraggableContainer(
                                onDragDelta = { deltaY ->
                                    collapseOffsetPx =
                                        (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                                }
                            ) {
                                EventsEmptyState(
                                    message = "No archived events",
                                    iconRes = R.drawable.ic_schedule
                                )
                            }
                        } else {
                            EventsGrid(
                                events = state.archivedEvents,
                                savedIds = state.savedIds,
                                likedIds = state.likedIds,
                                onSaveToggle = onToggleSave,
                                onLikeToggle = onToggleLike,
                                onOpenDetails = { id ->
                                    state.archivedEvents.firstOrNull { it.id == id }?.let(onOpenEvent)
                                },
                                actions = listOf(
                                    CardAction.RESTORE,
                                    CardAction.DELETE
                                ),
                                onCardAction = { action, event ->
                                    when (action) {
                                        CardAction.RESTORE -> onRestoreEvent(event)
                                        CardAction.DELETE -> onDeleteEvent(event)
                                        CardAction.EDIT -> onEditEvent(event)
                                        CardAction.ARCHIVE -> onArchiveEvent(event)
                                    }
                                }
                            )
                        }
                    }

                    ProfileSection.SETTINGS -> ProfileSettings(
                        email = state.email,
                        onLogout = onLogout,
                        onPlaceholder = { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        }
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )
            }
        }

        // LAYER 3 (zIndex = 4f..5f): Floating Avatar, Name & Email gliding to top-left
        // right over the open cover photo, plus pinned top-right 3-line menu button.
        val hasCover = !state.coverUri.isNullOrBlank()
        val isDarkTop = hasCover && topAdaptiveColor.luminance() < 0.42f

        val avatarSize = lerpDp(ExpandedAvatarSize, CollapsedAvatarSize, scrollProgress)
        val avatarX = lerpDp((screenWidth - ExpandedAvatarSize) / 2f, 16.dp, scrollProgress)
        val avatarY = lerpDp(
            coverHeight - (ExpandedAvatarSize / 2f),
            statusBarTop + 9.dp,
            scrollProgress
        )
        val avatarBorderWidth = lerpDp(3.dp, 2.dp, scrollProgress)
        val editBadgeAlpha = (1f - scrollProgress * 2.5f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .offset(x = avatarX, y = avatarY)
                .zIndex(4f)
        ) {
            AvatarImage(
                avatarUri = state.avatarUri,
                avatarSize = avatarSize,
                borderWidth = avatarBorderWidth,
                editBadgeAlpha = editBadgeAlpha,
                onClick = { photoSheetOpen = true }
            )
        }

        val infoTop = lerpDp(coverHeight + 52.dp, statusBarTop + 7.dp, scrollProgress)
        val infoStart = lerpDp(16.dp, 64.dp, scrollProgress)
        val infoEnd = lerpDp(16.dp, 64.dp, scrollProgress)
        val infoBias = lerpFloat(0f, -1f, scrollProgress)

        val nameSizeSp = lerpFloat(22f, 17f, scrollProgress)
        val nameLineSp = lerpFloat(25f, 20f, scrollProgress)
        val emailSizeSp = lerpFloat(13f, 12f, scrollProgress)
        val emailLineSp = lerpFloat(16f, 14f, scrollProgress)

        val dockedNameColor = if (isDarkTop) Color.White else ProfileNavy
        val dockedEmailColor = if (isDarkTop) Color.White.copy(alpha = 0.88f) else ProfileGrayBlue
        val nameColor = lerpColor(ProfileNavy, dockedNameColor, scrollProgress)
        val emailColor = lerpColor(ProfileGrayBlue, dockedEmailColor, scrollProgress)
        val dockedShadow = if (hasCover && scrollProgress > 0.1f) {
            Shadow(
                color = if (isDarkTop) {
                    Color.Black.copy(alpha = 0.45f * scrollProgress)
                } else {
                    Color.White.copy(alpha = 0.80f * scrollProgress)
                },
                offset = Offset(0f, 1f),
                blurRadius = 6f
            )
        } else {
            Shadow.None
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = infoTop, start = infoStart, end = infoEnd)
                .zIndex(4f)
        ) {
            Column(
                modifier = Modifier.align(BiasAlignment(infoBias, 0f)),
                horizontalAlignment = if (scrollProgress < 0.5f) {
                    Alignment.CenterHorizontally
                } else {
                    Alignment.Start
                }
            ) {
                Text(
                    text = state.displayName,
                    style = TextStyle(
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Bold,
                        fontSize = nameSizeSp.sp,
                        lineHeight = nameLineSp.sp,
                        color = nameColor,
                        shadow = dockedShadow
                    ),
                    textAlign = if (scrollProgress < 0.5f) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitle = state.email.ifBlank { "Student" }
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Normal,
                        fontSize = emailSizeSp.sp,
                        lineHeight = emailLineSp.sp,
                        color = emailColor,
                        shadow = dockedShadow
                    ),
                    textAlign = if (scrollProgress < 0.5f) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Top-right 3-line menu button pinned cleanly above the cover banner.
        MenuButton(
            onClick = { onSectionChange(ProfileSection.SETTINGS) },
            tint = if (isDarkTop) Color.White else ProfileNavy,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 12.dp, top = 4.dp)
                .zIndex(5f)
        )
    }

    if (photoSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { photoSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Customize Profile",
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    color = ProfileNavy
                )

                Spacer(modifier = Modifier.height(4.dp))

                PhotoActionRow(
                    title = "Change Profile Photo",
                    subtitle = "Update your circular profile avatar",
                    iconRes = R.drawable.tab_profile_person,
                    tint = ProfileNavy,
                    onClick = {
                        photoSheetOpen = false
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                PhotoActionRow(
                    title = "Change Cover Background",
                    subtitle = "Set a full-bleed banner with adaptive edge fade",
                    iconRes = R.drawable.ic_palette,
                    tint = LavenderText,
                    onClick = {
                        photoSheetOpen = false
                        coverPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                if (!state.coverUri.isNullOrBlank() || !state.avatarUri.isNullOrBlank()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = ProfileDivider.copy(alpha = 0.5f)
                    )
                }

                if (!state.coverUri.isNullOrBlank()) {
                    PhotoActionRow(
                        title = "Remove Cover Background",
                        subtitle = "Reset top banner back to clean canvas",
                        iconRes = R.drawable.ic_archive,
                        tint = QadamError,
                        onClick = {
                            photoSheetOpen = false
                            onUpdateCoverUri(null)
                        }
                    )
                }

                if (!state.avatarUri.isNullOrBlank()) {
                    PhotoActionRow(
                        title = "Remove Profile Photo",
                        subtitle = "Restore default avatar placeholder",
                        iconRes = R.drawable.ic_logout,
                        tint = QadamError,
                        onClick = {
                            photoSheetOpen = false
                            onUpdateAvatarUri(null)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTabDraggableContainer(
    onDragDelta: (Float) -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .draggable(
                state = rememberDraggableState { onDragDelta(it) },
                orientation = Orientation.Vertical
            )
    ) {
        content()
    }
}

@Composable
private fun PhotoActionRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(QadamWarmCardBg)
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = ProfileGrayBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Compact empty state for users who have not created any events yet. */
@Composable
private fun MyEventsEmptyState(
    onCreateEvent: () -> Unit,
    onDragDelta: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .draggable(
                state = rememberDraggableState { onDragDelta(it) },
                orientation = Orientation.Vertical
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_schedule),
                contentDescription = null,
                tint = ProfileGrayBlue,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "You haven't created any events yet",
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = ProfileGrayBlue,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            SubmitButton(
                onClick = onCreateEvent,
                label = "CREATE EVENT",
                fontSize = 20.sp,
                letterSpacing = 3.sp,
                modifier = Modifier.fillMaxWidth(0.75f)
            )
        }
    }
}

private fun tryPersistUriPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    } catch (_: SecurityException) {
        // Session-only grant is still valid; persistence is best-effort.
    }
}

private fun sampleCoverEdgeColors(context: Context, uri: Uri): EdgeColors {
    return try {
        val sampleBitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val targetW = 32
                val targetH = ((info.size.height.toFloat() / info.size.width.coerceAtLeast(1)) * targetW)
                    .toInt()
                    .coerceIn(8, 32)
                decoder.setTargetSize(targetW, targetH)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return EdgeColors()
            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 64) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return EdgeColors()
        }

        val w = sampleBitmap.width
        val h = sampleBitmap.height
        if (w <= 0 || h <= 0) return EdgeColors()

        val bandHeight = (h / 4).coerceAtLeast(1)
        val topColor = averageRegionColor(sampleBitmap, 0, bandHeight)
        val bottomColor = averageRegionColor(sampleBitmap, h - bandHeight, h)
        sampleBitmap.recycle()
        EdgeColors(top = topColor, bottom = bottomColor)
    } catch (_: Exception) {
        EdgeColors()
    }
}

private fun averageRegionColor(bitmap: Bitmap, startY: Int, endY: Int): Color {
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L
    for (y in startY until endY) {
        for (x in 0 until bitmap.width) {
            val px = bitmap.getPixel(x, y)
            rSum += android.graphics.Color.red(px)
            gSum += android.graphics.Color.green(px)
            bSum += android.graphics.Color.blue(px)
            count++
        }
    }
    if (count == 0L) return QadamBackground
    return Color(
        red = (rSum / count).toInt(),
        green = (gSum / count).toInt(),
        blue = (bSum / count).toInt()
    )
}
