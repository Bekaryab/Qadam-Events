package com.bekaryab.qadamevents.ui.events.details

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.events.components.EventCoverImage
import com.bekaryab.qadamevents.ui.theme.QadamBackground
import com.bekaryab.qadamevents.ui.theme.QadamDivider
import com.bekaryab.qadamevents.ui.theme.QadamGreen
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy
import com.bekaryab.qadamevents.ui.theme.QadamPurple
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

private val HeroFallbackPalettes = listOf(
    listOf(Color(0xFF475B99), Color(0xFF2E3768)),
    listOf(Color(0xFF3E6B6B), Color(0xFF1F3E48)),
    listOf(Color(0xFF6F49BF), Color(0xFF3A256E))
)

private val SheetOverlap = 28.dp
private val FloatingCardHeight = 84.dp

@Composable
fun EventDetailsScreen(
    event: Event,
    isBookmarked: Boolean,
    isLiked: Boolean,
    organizerLabel: String,
    onBack: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onLikeToggle: () -> Unit,
    onJoinToggle: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isJoined by rememberSaveable(event.id) { mutableStateOf(false) }

    val heroPalette = HeroFallbackPalettes[event.id.hashCode().mod(HeroFallbackPalettes.size)]
    val shortTime = remember(event.time) {
        event.time.substringAfter("·", "").trim().ifBlank { "Open" }
    }
    val shortLocation = remember(event.location) {
        event.location.substringBefore(",").substringAfter("·").trim()
            .ifBlank { event.location }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(QadamBackground)
    ) {
        val heroHeight = (maxHeight * 0.45f).coerceIn(270.dp, 380.dp)
        val sheetTopOffset = heroHeight - SheetOverlap
        val floatingCardTop = sheetTopOffset - (FloatingCardHeight / 2)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Layer 1: Full-bleed Hero Cover Image (~45% viewport height).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(Brush.verticalGradient(heroPalette))
                ) {
                    EventCoverImage(
                        uriString = event.coverImageUri,
                        contentDescription = event.title,
                        modifier = Modifier.fillMaxSize(),
                        fallback = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_events),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.size(72.dp)
                            )
                        }
                    )

                    // Top gradient scrim so Back / Share / Bookmark stay legible on bright photos.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.48f),
                                    0.36f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.30f)
                                )
                            )
                    )
                }

                // Layer 2: Rounded Bottom Info Sheet overlapping hero bottom edge.
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = sheetTopOffset)
                        .zIndex(1f)
                        .shadow(
                            elevation = 8.dp,
                            shape = sheetShape,
                            clip = false,
                            spotColor = Color(0xFF1A2248).copy(alpha = 0.16f),
                            ambientColor = Color(0xFF1A2248).copy(alpha = 0.08f)
                        ),
                    shape = sheetShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.90f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 58.dp, start = 20.dp, end = 20.dp, bottom = 108.dp)
                    ) {
                        val categoryText = event.category.ifBlank { "Event" }.uppercase(Locale.getDefault())
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = categoryText,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                color = QadamPurple,
                                maxLines = 1
                            )
                            Text(
                                text = "·",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = QadamMutedText
                            )
                            Text(
                                text = "by $organizerLabel",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = QadamMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = event.title,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.3).sp,
                            color = QadamNavy
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        HorizontalDivider(color = Color(0xFFEDF0F4))

                        val durationTag = remember(event.startMillis, event.endMillis) {
                            formatDurationTag(event.startMillis, event.endMillis)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_schedule),
                                contentDescription = null,
                                tint = QadamPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.time,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = QadamNavy
                                )
                                if (durationTag != null) {
                                    Text(
                                        text = durationTag,
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        color = QadamMutedText
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFEDF0F4))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_place),
                                contentDescription = null,
                                tint = QadamPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = event.location,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                color = QadamNavy,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Open map",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = QadamPurple,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(QadamPurple.copy(alpha = 0.10f))
                                    .clickable {
                                        val uri = Uri.parse("geo:0,0?q=${Uri.encode(event.location)}")
                                        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("No maps app installed")
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }

                        HorizontalDivider(color = Color(0xFFEDF0F4))

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "About",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            color = QadamNavy
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = event.description.ifBlank {
                                "Join fellow students and community members for ${event.title} at ${event.location}."
                            },
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = Color(0xFF475569)
                        )
                    }
                }

                // Layer 3: Floating "Key Highlights" Card straddling 50/50 across the seam.
                FloatingHighlightsCard(
                    dateLabel = event.dateBadge.ifBlank { "SOON" },
                    timeLabel = shortTime,
                    entryLabel = if (event.category.equals("Post", ignoreCase = true)) "Community" else "Free Entry",
                    cityLabel = shortLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = floatingCardTop, start = 20.dp, end = 20.dp)
                        .zIndex(2f)
                )
            }
        }

        // Top Floating Action Bar (Back, Share, Bookmark).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter)
                .zIndex(3f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OverlayActionButton(
                iconRes = R.drawable.ic_arrow_forward,
                contentDescription = "Back",
                mirrorIcon = true,
                onClick = onBack
            )

            Spacer(modifier = Modifier.weight(1f))

            OverlayActionButton(
                iconRes = R.drawable.ic_share,
                contentDescription = "Share event",
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "${event.title} · ${event.time} · ${event.location} via Qadam Events"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share event"))
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            OverlayActionButton(
                iconRes = if (isBookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_outline,
                contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark event",
                onClick = onBookmarkToggle
            )
        }

        // Sticky Bottom Registration & Like CTA Bar.
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .zIndex(3f)
                .shadow(
                    elevation = 12.dp,
                    clip = false,
                    spotColor = Color.Black.copy(alpha = 0.14f),
                    ambientColor = Color.Black.copy(alpha = 0.08f)
                ),
            color = Color.White,
            border = BorderStroke(1.dp, QadamDivider.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val heartScale by animateFloatAsState(
                    targetValue = if (isLiked) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "like-heart-scale"
                )
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isLiked) R.drawable.ic_heart else R.drawable.ic_heart_outline
                        ),
                        contentDescription = if (isLiked) "Unlike event" else "Like event",
                        tint = if (isLiked) Color(0xFFE53955) else QadamNavy,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = heartScale
                                scaleY = heartScale
                            }
                    )
                }

                val ctaColor by animateColorAsState(
                    targetValue = if (isJoined) QadamGreen else QadamPurple,
                    animationSpec = tween(durationMillis = 220),
                    label = "join-cta-color"
                )

                Button(
                    onClick = {
                        val nextState = !isJoined
                        isJoined = nextState
                        onJoinToggle(nextState)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (nextState) "You're registered for ${event.title}!"
                                else "Registration cancelled"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ctaColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isJoined) "Going ✓" else "Join Event",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 82.dp, start = 16.dp, end = 16.dp)
                .zIndex(4f)
        )
    }
}

@Composable
private fun FloatingHighlightsCard(
    dateLabel: String,
    timeLabel: String,
    entryLabel: String,
    cityLabel: String,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .height(FloatingCardHeight)
            .shadow(
                elevation = 16.dp,
                shape = cardShape,
                clip = false,
                spotColor = Color(0xFF161D42).copy(alpha = 0.30f),
                ambientColor = Color(0xFF161D42).copy(alpha = 0.14f)
            ),
        shape = cardShape,
        color = Color(0xFFFCFEFE),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.95f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HighlightMetric(
                iconRes = R.drawable.ic_schedule,
                topText = dateLabel,
                bottomText = timeLabel,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .height(42.dp)
                    .width(1.dp)
                    .background(QadamDivider.copy(alpha = 0.65f))
            )

            HighlightMetric(
                iconRes = R.drawable.ic_events,
                topText = entryLabel,
                bottomText = "Open Access",
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .height(42.dp)
                    .width(1.dp)
                    .background(QadamDivider.copy(alpha = 0.65f))
            )

            HighlightMetric(
                iconRes = R.drawable.ic_place,
                topText = cityLabel,
                bottomText = "Venue",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HighlightMetric(
    iconRes: Int,
    topText: String,
    bottomText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = QadamPurple,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = topText,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            lineHeight = 16.sp,
            color = QadamNavy,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = bottomText,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            color = QadamMutedText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatDurationTag(startMillis: Long?, endMillis: Long?): String? {
    if (startMillis == null || endMillis == null || endMillis <= startMillis) return null
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(endMillis - startMillis)
    if (totalMinutes <= 0L) return null
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m duration"
        hours > 0 -> "$hours hour${if (hours == 1L) "" else "s"} duration"
        else -> "$minutes min duration"
    }
}

@Composable
private fun OverlayActionButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    mirrorIcon: Boolean = false
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        if (mirrorIcon) scaleX = -1f
                    }
            )
        }
    }
}
