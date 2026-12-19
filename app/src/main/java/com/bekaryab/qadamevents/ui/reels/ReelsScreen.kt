package com.bekaryab.qadamevents.ui.reels



import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.ui.events.components.EventCoverImage
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import kotlinx.coroutines.launch

private const val TAG = "ReelsPlayer"

private val MediaTop = Color(0xFF26235C)
private val MediaBottom = Color(0xFF0E2E33)
private val Accent = Color(0xFF7357FF)
private val SheetBackground = Color(0xFFF4F7F7)
private val SheetNavy = Color(0xFF2E3768)
private val SheetMuted = Color(0xFF5B6B7C)

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ReelsScreen(
    viewModel: ReelsViewModel,
    onOpenEvent: (Event) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomOverlay: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feeds = ReelFeed.entries
    val demo = remember(state.feed) { viewModel.demoFor(state.feed) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val pagerState = rememberPagerState(
        initialPage = remember { feeds.indexOf(state.feed).coerceAtLeast(0) },
        pageCount = { feeds.size }
    )
    var navigatedOut by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                navigatedOut = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep ViewModel feed synchronized when user swipes vertically between reels.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .collect { (settled, scrolling) ->
                if (!scrolling) {
                    val targetFeed = feeds.getOrNull(settled) ?: return@collect
                    if (targetFeed != viewModel.uiState.value.feed) {
                        viewModel.selectFeed(targetFeed)
                    }
                }
            }
    }

    // Smoothly scroll the VerticalPager when top feed tabs or auto-advance change the feed.
    LaunchedEffect(state.feed) {
        val targetIndex = feeds.indexOf(state.feed)
        if (targetIndex >= 0 && pagerState.currentPage != targetIndex) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    fun placeholder(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val isModalPaused = state.eventSheetOpen || navigatedOut

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MediaBottom)
    ) {
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageFeed = feeds[pageIndex]
            val pageDemo = remember(pageFeed) { viewModel.demoFor(pageFeed) }
            val isActivePage =
                pagerState.settledPage == pageIndex && !pagerState.isScrollInProgress
            val pageUiState = if (pageFeed == state.feed) {
                state
            } else {
                ReelsUiState(feed = pageFeed)
            }

            ReelPagerItem(
                pageFeed = pageFeed,
                demo = pageDemo,
                pageUiState = pageUiState,
                isActivePage = isActivePage,
                isModalPaused = isModalPaused,
                bottomOverlay = bottomOverlay,
                onAutoAdvance = { nextFeed -> viewModel.selectFeed(nextFeed) },
                onLikeToggle = viewModel::toggleLike,
                onCommentsOpen = { viewModel.setCommentsOpen(true) },
                onShare = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${pageDemo.title} via Qadam Events")
                    }
                    context.startActivity(Intent.createChooser(send, "Share reel"))
                },
                onSaveToggle = viewModel::toggleSave,
                onMoreOpen = { viewModel.setMoreOpen(true) },
                onFollowToggle = viewModel::toggleFollow,
                onEventOpen = {
                    navigatedOut = true
                    onOpenEvent(pageDemo.event)
                }
            )
        }

        TopControls(
            feed = state.feed,
            onFeedSelected = viewModel::selectFeed,
            onSearchClick = { placeholder("Reels search is coming soon") },
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        )

        if (state.eventSheetOpen) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.setEventSheetOpen(false) },
                sheetState = sheetState,
                dragHandle = { BottomSheetDefaults.DragHandle() },
                containerColor = SheetBackground
            ) {
                EventDetailsSheet(event = demo.event)
            }
        }

        if (state.commentsOpen) {
            CommentsDialog(onDismiss = { viewModel.setCommentsOpen(false) })
        }

        if (state.moreOpen) {
            MoreMenu(
                onDismiss = { viewModel.setMoreOpen(false) },
                onPlaceholder = {
                    viewModel.setMoreOpen(false)
                    placeholder("$it is coming soon")
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp + bottomOverlay)
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ReelPagerItem(
    pageFeed: ReelFeed,
    demo: ReelDemo,
    pageUiState: ReelsUiState,
    isActivePage: Boolean,
    isModalPaused: Boolean,
    bottomOverlay: Dp,
    onAutoAdvance: (ReelFeed) -> Unit,
    onLikeToggle: () -> Unit,
    onCommentsOpen: () -> Unit,
    onShare: () -> Unit,
    onSaveToggle: () -> Unit,
    onMoreOpen: () -> Unit,
    onFollowToggle: () -> Unit,
    onEventOpen: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isBuffering by remember(pageFeed) { mutableStateOf(demo.videoRes != null) }
    var isPlaying by remember(pageFeed) { mutableStateOf(false) }
    var playbackError by remember(pageFeed) { mutableStateOf<String?>(null) }
    var reloadKey by remember(pageFeed) { mutableIntStateOf(0) }

    val player = remember(context, pageFeed, demo.videoRes) {
        if (demo.videoRes == null) {
            null
        } else {
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 1_500,
                    /* maxBufferMs = */ 5_000,
                    /* bufferForPlaybackMs = */ 250,
                    /* bufferForPlaybackAfterRebufferMs = */ 500
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            val renderersFactory = DefaultRenderersFactory(context)
                .setEnableDecoderFallback(true)
                .setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                    val decoders = MediaCodecSelector.DEFAULT.getDecoderInfos(
                        mimeType,
                        requiresSecureDecoder,
                        requiresTunnelingDecoder
                    )
                    // Skip buggy emulator goldfish codecs; real devices are unaffected
                    val filtered = decoders.filterNot {
                        it.name.contains("goldfish", ignoreCase = true)
                    }
                    filtered.ifEmpty { decoders }
                }

            ExoPlayer.Builder(context, renderersFactory)
                .setLoadControl(loadControl)
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_OFF
                    playWhenReady = false
                }
        }
    }

    if (player != null) {
        LaunchedEffect(player, demo.videoRes, reloadKey) {
            playbackError = null
            val videoRes = demo.videoRes ?: return@LaunchedEffect
            isBuffering = true
            val uri = Uri.parse("android.resource://${context.packageName}/$videoRes")
            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setMediaId(pageFeed.name)
                .build()
            player.setMediaItem(mediaItem)
            player.prepare()
        }

        LaunchedEffect(player, isActivePage, isModalPaused) {
            val canResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (isActivePage && !isModalPaused && canResume) {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0)
                }
                player.playWhenReady = true
            } else {
                player.playWhenReady = false
                player.pause()
                if (!isActivePage && player.playbackState != Player.STATE_IDLE) {
                    player.seekTo(0)
                }
            }
        }

        DisposableEffect(lifecycleOwner, player, isActivePage, isModalPaused) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE,
                    Lifecycle.Event.ON_STOP -> {
                        player.playWhenReady = false
                        player.pause()
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (isActivePage && !isModalPaused) {
                            if (player.playbackState == Player.STATE_ENDED) {
                                player.seekTo(0)
                            }
                            player.playWhenReady = true
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        DisposableEffect(player) {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> isBuffering = true
                        Player.STATE_READY -> isBuffering = false
                        Player.STATE_ENDED -> {
                            isBuffering = false
                            if (isActivePage) {
                                nextVideoFeed(pageFeed)?.let(onAutoAdvance)
                            }
                        }
                        Player.STATE_IDLE -> Unit
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onRenderedFirstFrame() {
                    isBuffering = false
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e(TAG, "Playback error (${error.errorCodeName})", error)
                    isBuffering = false
                    playbackError = "Unable to play video (${error.errorCodeName})"
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                player.release()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ReelMedia(
            player = player,
            videoRes = demo.videoRes,
            isBuffering = isBuffering,
            playbackError = playbackError,
            onRetry = { reloadKey++ }
        )

        // Readability scrims: subtle top shade, stronger bottom gradient.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.25f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.65f)
                    )
                )
        )

        ReelToolbar(
            state = pageUiState,
            demo = demo,
            onLikeToggle = onLikeToggle,
            onCommentsOpen = onCommentsOpen,
            onShare = onShare,
            onSaveToggle = onSaveToggle,
            onMoreOpen = onMoreOpen,
            bottomOverlay = bottomOverlay,
            modifier = Modifier.align(Alignment.BottomEnd)
        )

        BottomContent(
            state = pageUiState,
            demo = demo,
            player = player,
            hasVideo = demo.videoRes != null,
            isActivePage = isActivePage,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onFollowToggle = onFollowToggle,
            onEventOpen = {
                player?.pause()
                onEventOpen()
            },
            bottomOverlay = bottomOverlay,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
private fun ReelMedia(
    player: ExoPlayer?,
    videoRes: Int?,
    isBuffering: Boolean,
    playbackError: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MediaTop, MediaBottom)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .background(
                    Color.White.copy(alpha = 0.06f),
                    CircleShape
                )
        )
        Icon(
            painter = painterResource(id = R.drawable.tab_reels_video),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.18f),
            modifier = Modifier.size(96.dp)
        )

        if (videoRes != null && player != null) {
            ReelVideoPlayer(
                player = player,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (videoRes != null && isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(34.dp)
            )
        }

        if (playbackError != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = playbackError,
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text(
                        text = "Retry",
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private val videoFeeds = listOf(ReelFeed.FOR_YOU, ReelFeed.EVENTS)

private fun nextVideoFeed(current: ReelFeed): ReelFeed? {
    if (current !in videoFeeds) return null
    return videoFeeds[(videoFeeds.indexOf(current) + 1) % videoFeeds.size]
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ReelVideoPlayer(
    player: ExoPlayer,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setKeepContentOnPlayerReset(true)
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        },
        update = { playerView ->
            if (playerView.player !== player) {
                playerView.player = player
            }
        },
        modifier = modifier
    )
}

@Composable
private fun TopControls(
    feed: ReelFeed,
    onFeedSelected: (ReelFeed) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReelFeed.entries.forEach { option ->
                FeedLabel(
                    option = option,
                    selected = option == feed,
                    onClick = { onFeedSelected(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        IconButton(
            onClick = onSearchClick,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.tab_explore_search),
                contentDescription = "Search reels",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RowScope.FeedLabel(
    option: ReelFeed,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = option.label,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = if (selected) Accent else Color.White.copy(alpha = 0.80f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReelToolbar(
    state: ReelsUiState,
    demo: ReelDemo,
    onLikeToggle: () -> Unit,
    onCommentsOpen: () -> Unit,
    onShare: () -> Unit,
    onSaveToggle: () -> Unit,
    onMoreOpen: () -> Unit,
    bottomOverlay: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val likeCount = demo.baseLikes + if (state.liked) 1 else 0
    Column(
        modifier = modifier.padding(end = 8.dp, bottom = 16.dp + bottomOverlay),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ToolbarAction(
            iconRes = if (state.liked) R.drawable.ic_heart else R.drawable.ic_heart_outline,
            contentDescription = "Like reel",
            label = ReelsViewModel.formatCount(likeCount),
            onClick = onLikeToggle
        )

        ToolbarAction(
            iconRes = R.drawable.ic_comment,
            contentDescription = "Open comments",
            label = ReelsViewModel.formatCount(demo.comments),
            onClick = onCommentsOpen
        )

        ToolbarAction(
            iconRes = R.drawable.ic_share,
            contentDescription = "Share reel",
            label = ReelsViewModel.formatCount(demo.shares),
            onClick = onShare
        )

        ToolbarAction(
            iconRes = if (state.saved) R.drawable.ic_bookmark else R.drawable.ic_bookmark_outline,
            contentDescription = "Save reel",
            label = "Save",
            onClick = onSaveToggle
        )

        IconButton(
            onClick = onMoreOpen,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_more_vert),
                contentDescription = "More actions",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ToolbarAction(
    iconRes: Int,
    contentDescription: String,
    label: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = label,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun BottomContent(
    state: ReelsUiState,
    demo: ReelDemo,
    player: ExoPlayer?,
    hasVideo: Boolean,
    isActivePage: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onFollowToggle: () -> Unit,
    onEventOpen: () -> Unit,
    bottomOverlay: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 76.dp, bottom = 10.dp + bottomOverlay)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = R.drawable.tab_profile_person),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = demo.creatorName,
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = demo.timeLocation,
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FollowText(
                followed = state.followed,
                onClick = onFollowToggle
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = demo.title,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 22.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = demo.caption,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        LinkedEventCard(
            demo = demo,
            onOpen = onEventOpen
        )

        Spacer(modifier = Modifier.height(8.dp))

        ReelProgress(
            player = player,
            active = hasVideo && isActivePage,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            feedKey = state.feed
        )
    }
}

@Composable
private fun FollowText(
    followed: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = if (followed) "Following" else "Follow",
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            color = if (followed) Color.White.copy(alpha = 0.70f) else Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun LinkedEventCard(
    demo: ReelDemo,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_schedule),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = demo.event.title,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = demo.event.time,
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            EventMetaLine(
                iconRes = R.drawable.ic_place,
                text = demo.event.location
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onOpen,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_forward),
                contentDescription = "Open event",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun EventMetaLine(
    iconRes: Int,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EventDetailsSheet(
    event: Event,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        EventCoverImage(
            uriString = event.coverImageUri,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (event.coverImageUri.isNullOrBlank()) 120.dp else 160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFC9D4F2), Color(0xFF9FB4DD))
                    )
                ),
            fallback = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_schedule),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(32.dp)
                )
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = event.title,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            color = SheetNavy,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        SheetMetaLine(iconRes = R.drawable.ic_schedule, text = event.time)
        Spacer(modifier = Modifier.height(4.dp))
        SheetMetaLine(iconRes = R.drawable.ic_place, text = event.location)

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = event.category.ifBlank { "Event" },
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = SheetNavy,
                maxLines = 1,
                modifier = Modifier
                    .background(Color(0xFFE4E7FA), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = event.description.ifBlank { "Details for this event are coming soon." },
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = SheetMuted
        )
    }
}

@Composable
private fun SheetMetaLine(
    iconRes: Int,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = SheetMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            fontFamily = AlumniSansSc,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = SheetNavy,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReelProgress(
    player: ExoPlayer?,
    active: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    feedKey: ReelFeed,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var progress by remember(feedKey, active) { mutableFloatStateOf(0f) }

    LaunchedEffect(player, lifecycleOwner, active, isPlaying, isBuffering, feedKey) {
        if (!active || player == null) {
            progress = 0f
            return@LaunchedEffect
        }

        val snapshotDuration = player.duration
        if (snapshotDuration > 0L) {
            progress = (player.currentPosition.toFloat() / snapshotDuration).coerceIn(0f, 1f)
        }

        if (!isPlaying || isBuffering) return@LaunchedEffect

        // Poll ExoPlayer on vsync (~60fps) while actively playing so the
        // progress line advances smoothly and freezes cleanly when paused.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameMillis {
                    val duration = player.duration
                    if (duration > 0L) {
                        progress = (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f)
                    }
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50))
    ) {
        drawRect(color = Color.White.copy(alpha = 0.25f))
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0f) {
            drawRoundRect(
                color = Color.White,
                size = Size(width = size.width * clamped, height = size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}

@Composable
private fun CommentsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Comments (demo)",
                fontFamily = AlumniSansSc,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 24.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "Aigerim • That atmosphere was unreal!",
                    fontFamily = AlumniSansSc,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dias • Who is joining next year?",
                    fontFamily = AlumniSansSc,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Commenting is not connected yet.",
                    fontFamily = AlumniSansSc,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    fontFamily = AlumniSansSc,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
            }
        }
    )
}

@Composable
private fun MoreMenu(
    onDismiss: () -> Unit,
    onPlaceholder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(end = 56.dp)) {
        DropdownMenu(
            expanded = true,
            onDismissRequest = onDismiss
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Report",
                        fontFamily = AlumniSansSc,
                        fontSize = 15.sp
                    )
                },
                onClick = { onPlaceholder("Report") }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Not interested",
                        fontFamily = AlumniSansSc,
                        fontSize = 15.sp
                    )
                },
                onClick = { onPlaceholder("Not interested") }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Copy link",
                        fontFamily = AlumniSansSc,
                        fontSize = 15.sp
                    )
                },
                onClick = { onPlaceholder("Copy link") }
            )
        }
    }
}