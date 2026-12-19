package com.bekaryab.qadamevents.ui.events.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamError
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy

private val CardNavy = QadamNavy
private val CharcoalNavy = Color(0xFF1B202D)
private val CardGlassBorder = Color.White.copy(alpha = 0.72f)
private val CardGlassFill = Color.White.copy(alpha = 0.52f)

// Scenic gradient tones behind full-bleed cards when no cover image exists.
private val CardGradientTones = listOf(
    listOf(Color(0xFF5D76A8), Color(0xFF2D3C5E)),
    listOf(Color(0xFF4F877D), Color(0xFF254846)),
    listOf(Color(0xFF7B63B8), Color(0xFF3E2D6E))
)

/**
 * Shared event card used by every Profile tab (no per-tab duplicates).
 *
 * The card shows no save/like toggle UI, but [isSaved], [isLiked],
 * [onSaveClick], and [onLikeClick] are intentionally retained: the SAVES and
 * LIKES tabs still filter on them, so tab functionality is preserved and the
 * toggles can be re-attached to future UI without signature changes.
 */
/** Owner management actions offered through the card overflow menu. */
enum class CardAction(val label: String) {
    EDIT("Edit"),
    ARCHIVE("Archive"),
    DELETE("Delete"),
    RESTORE("Restore")
}

/**
 * Velvety matte dark charcoal-navy (#1B202D) frosted glass blur overlay over
 * the lower ~45% of the card, feathering smoothly upward into the crisp photo
 * above with zero hard line or visible seam.
 */
@Composable
fun FeatheredGlassyBottomOverlay(
    coverImageUri: String?,
    modifier: Modifier = Modifier,
    fadeStartFraction: Float = 0.38f,
    blurRadius: Dp = 18.dp
) {
    val s0 = fadeStartFraction.coerceIn(0.20f, 0.65f)
    val s1 = (s0 + 0.11f).coerceAtMost(0.80f)
    val s2 = (s0 + 0.22f).coerceAtMost(0.86f)
    val s3 = (s0 + 0.34f).coerceAtMost(0.92f)
    val s4 = (s0 + 0.44f).coerceAtMost(0.97f)

    Box(modifier = modifier.fillMaxSize()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !coverImageUri.isNullOrBlank()) {
            EventCoverImage(
                uriString = coverImageUri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(blurRadius)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                s0 to Color.Transparent,
                                s1 to Color.Black.copy(alpha = 0.24f),
                                s2 to Color.Black.copy(alpha = 0.68f),
                                s3 to Color.Black,
                                1.00f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )
        }

        // Velvety matte charcoal-navy (#1B202D) vertical gradient feathering seamlessly upward.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        s0 to Color.Transparent,
                        s1 to CharcoalNavy.copy(alpha = 0.16f),
                        s2 to CharcoalNavy.copy(alpha = 0.52f),
                        s3 to CharcoalNavy.copy(alpha = 0.84f),
                        s4 to CharcoalNavy.copy(alpha = 0.96f),
                        1.00f to CharcoalNavy
                    )
                )
        )
    }
}

/**
 * Date badge docked flush into the top-left corner of a clipped card (`0.dp`
 * top/start offset), rounded only on its exposed inner (`bottomEnd`) corner.
 */
@Composable
fun CornerDockedDateBadge(
    dateBadge: String,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(bottomEnd = 18.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(badgeShape)
            .background(Color.White, badgeShape)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = dateBadge,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.5.sp,
            color = CardNavy,
            maxLines = 1
        )
    }
}

@Composable
fun ProfileEventCard(
    event: Event,
    isSaved: Boolean,
    isLiked: Boolean,
    onSaveClick: () -> Unit,
    onLikeClick: () -> Unit,
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<CardAction> = emptyList(),
    onAction: (CardAction, Event) -> Unit = { _, _ -> }
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val cardPalette = CardGradientTones[event.id.hashCode().mod(CardGradientTones.size)]
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        onClick = onOpenClick,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                clip = false,
                spotColor = CharcoalNavy.copy(alpha = 0.18f),
                ambientColor = CharcoalNavy.copy(alpha = 0.10f)
            ),
        shape = cardShape,
        color = CharcoalNavy,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(238.dp)
                .background(Brush.verticalGradient(cardPalette))
        ) {
            // Full-bleed cover photo filling the entire card.
            EventCoverImage(
                uriString = event.coverImageUri,
                contentDescription = event.title,
                modifier = Modifier.fillMaxSize(),
                fallback = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_events),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .padding(bottom = 68.dp)
                            .size(44.dp)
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

            // Translucent circular glass 3-dot button at top-right.
            if (actions.isNotEmpty()) {
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .background(CardGlassFill, CircleShape)
                                .border(1.dp, CardGlassBorder, CircleShape)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_more_vert),
                                contentDescription = "Event actions",
                                tint = CardNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        actions.forEach { action ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = action.label,
                                        fontFamily = AlumniSansSc,
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    if (action == CardAction.DELETE) {
                                        confirmDelete = true
                                    } else {
                                        onAction(action, event)
                                    }
                                }
                            )
                        }
                    }
                }
                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = {
                            Text(
                                text = "Delete \"${event.title}\"?",
                                fontFamily = AlumniSansSc,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        text = {
                            Text(
                                text = "This will permanently delete the event. " +
                                    "This cannot be undone.",
                                fontFamily = AlumniSansSc,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    confirmDelete = false
                                    onAction(CardAction.DELETE, event)
                                }
                            ) {
                                Text(
                                    text = "Delete",
                                    fontFamily = AlumniSansSc,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = QadamError
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text(
                                    text = "Cancel",
                                    fontFamily = AlumniSansSc,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    )
                }
            }

            // Crisp white typography & iconography over the dark charcoal frosted area.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp)
            ) {
                Text(
                    text = event.title,
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                InfoLine(
                    iconRes = R.drawable.ic_place,
                    text = event.location,
                    modifier = Modifier.padding(end = 6.dp)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_schedule),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = event.time,
                            fontFamily = AlumniSansSc,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenClick)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color.White, CircleShape)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_forward),
                                contentDescription = "Open event details",
                                tint = CardNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(
    iconRes: Int,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.80f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Two-column event grid shared by the MY EVENTS, SAVES, and LIKES tabs. */
@Composable
fun EventsGrid(
    events: List<Event>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onSaveToggle: (String) -> Unit,
    onLikeToggle: (String) -> Unit,
    onOpenDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
    actions: List<CardAction> = emptyList(),
    onCardAction: (CardAction, Event) -> Unit = { _, _ -> }
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(events, key = { it.id }) { event ->
            ProfileEventCard(
                event = event,
                isSaved = event.id in savedIds,
                isLiked = event.id in likedIds,
                onSaveClick = { onSaveToggle(event.id) },
                onLikeClick = { onLikeToggle(event.id) },
                onOpenClick = { onOpenDetails(event.id) },
                actions = actions,
                onAction = onCardAction
            )
        }
    }
}

/** Centered empty state for tabs with no items yet. */
@Composable
fun EventsEmptyState(
    message: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = QadamMutedText,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = QadamMutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}
