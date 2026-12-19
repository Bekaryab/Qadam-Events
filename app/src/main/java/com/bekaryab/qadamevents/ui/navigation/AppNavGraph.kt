
package com.bekaryab.qadamevents.ui.navigation

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.bekaryab.qadamevents.data.repository.FcmTokenRepository
import com.bekaryab.qadamevents.domain.model.Event
import com.bekaryab.qadamevents.domain.repository.AnalyticsRepository
import com.bekaryab.qadamevents.domain.repository.AnalyticsScreens
import com.bekaryab.qadamevents.domain.repository.AuthRepository
import com.bekaryab.qadamevents.notifications.NotificationPermissionEffect
import com.bekaryab.qadamevents.ui.auth.AuthBackgroundSlot
import com.bekaryab.qadamevents.ui.auth.AuthUiState
import com.bekaryab.qadamevents.ui.auth.KineticAuthHeader
import com.bekaryab.qadamevents.ui.auth.LoginFormCard
import com.bekaryab.qadamevents.ui.auth.LoginHeader
import com.bekaryab.qadamevents.ui.auth.LoginViewModel
import com.bekaryab.qadamevents.ui.auth.RegisterFormCard
import com.bekaryab.qadamevents.ui.auth.RegistrationHeader
import com.bekaryab.qadamevents.ui.auth.RegisterViewModel
import com.bekaryab.qadamevents.ui.events.create.CreateEventScreen
import com.bekaryab.qadamevents.ui.events.create.CreateEventViewModel
import com.bekaryab.qadamevents.ui.events.details.EventDetailsScreen
import com.bekaryab.qadamevents.ui.events.manage.EventManageViewModel
import com.bekaryab.qadamevents.ui.explore.ExploreScreen
import com.bekaryab.qadamevents.ui.explore.ExploreViewModel
import com.bekaryab.qadamevents.ui.profile.ProfileScreen
import com.bekaryab.qadamevents.ui.profile.ProfileSection
import com.bekaryab.qadamevents.ui.profile.ProfileViewModel
import com.bekaryab.qadamevents.ui.reels.ReelsScreen
import com.bekaryab.qadamevents.ui.reels.ReelsViewModel
import com.bekaryab.qadamevents.ui.theme.QadamAuthBackground
import com.bekaryab.qadamevents.ui.theme.QadamBackground
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun AppNavGraph(
    loginViewModel: LoginViewModel = koinViewModel(),
    registerViewModel: RegisterViewModel = koinViewModel()
) {
    val loginState by loginViewModel.uiState.collectAsStateWithLifecycle()
    val registerState by registerViewModel.uiState.collectAsStateWithLifecycle()

    // Firebase session state.
    val authRepository: AuthRepository = koinInject()
    val sessionUser by authRepository.authState.collectAsStateWithLifecycle()

    val analyticsRepository: AnalyticsRepository = koinInject()
    val fcmTokenRepository: FcmTokenRepository = koinInject()

    LaunchedEffect(sessionUser?.uid) {
        if (sessionUser?.uid != null) {
            fcmTokenRepository.syncCurrentToken().onFailure { error ->
                Log.w("AppNavGraph", "Failed to sync FCM token", error)
            }
        }
    }

    // null = session is still resolving.
    var destination by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(sessionUser) {
        if (sessionUser != null) {
            if (destination != "home") {
                destination = "home"
            }
        } else {
            if (loginState.user != null) {
                loginViewModel.logout()
            }
            if (registerState.user != null) {
                registerViewModel.resetState()
            }
            if (destination == null || destination == "home") {
                destination = "login"
            }
        }
    }

    LaunchedEffect(destination) {
        when (destination) {
            "login" -> analyticsRepository.logScreenView(AnalyticsScreens.LOGIN)
            "register" -> analyticsRepository.logScreenView(AnalyticsScreens.REGISTER)
        }
    }

    val currentUser = sessionUser

    when (destination) {

        "login", "register" -> {
            AuthFlowScreen(
                isRegister = destination == "register",
                loginState = loginState,
                registerState = registerState,
                onLogin = loginViewModel::login,
                onRegister = registerViewModel::register,
                onOpenRegister = { destination = "register" },
                onOpenLogin = { destination = "login" }
            )
        }

        "home" -> {

            // Bottom navigation state.
            var tab by remember {
                mutableStateOf(QadamTab.Profile)
            }

            val reelsViewModel: ReelsViewModel = koinViewModel()

            // Create event ViewModel.
            val createViewModel: CreateEventViewModel = koinViewModel()

            // Location-enabled Explore ViewModel.
            val exploreViewModel: ExploreViewModel = koinViewModel()

            // Event management ViewModel.
            val manageViewModel: EventManageViewModel = koinViewModel()

            // Profile ViewModel.
            val profileViewModel: ProfileViewModel = koinViewModel()

            val manageState by manageViewModel.uiState.collectAsStateWithLifecycle()
            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()

            var profileSectionName by rememberSaveable {
                mutableStateOf(ProfileSection.MY_EVENTS.name)
            }
            var selectedEventForDetails by remember {
                mutableStateOf<Event?>(null)
            }

            val currentUid = currentUser?.uid

            BackHandler(enabled = selectedEventForDetails != null) {
                selectedEventForDetails = null
            }

            LaunchedEffect(tab, selectedEventForDetails) {
                if (selectedEventForDetails == null) {
                    analyticsRepository.logScreenView(
                        when (tab) {
                            QadamTab.Create -> AnalyticsScreens.CREATE
                            QadamTab.Explore -> AnalyticsScreens.EXPLORE
                            QadamTab.Reels -> AnalyticsScreens.REELS
                            QadamTab.Profile -> AnalyticsScreens.PROFILE
                        }
                    )
                }
            }

            NotificationPermissionEffect()

            Box(modifier = Modifier.fillMaxSize()) {
                if (tab == QadamTab.Reels) {

                // Reels overlay.
                Box(modifier = Modifier.fillMaxSize()) {

                    val navBottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding()

                    ReelsScreen(
                        viewModel = reelsViewModel,
                        onOpenEvent = { selectedEventForDetails = it },
                        bottomOverlay = navBottom + 72.dp,
                        modifier = Modifier.fillMaxSize()
                    )

                    QadamBottomBar(
                        selectedTab = tab,
                        onTabSelected = { tab = it },
                        translucent = true,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    )
                }

            } else {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(QadamBackground)
                ) {

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {

                        if (tab == QadamTab.Profile) {

                            ProfileScreen(
                                state = profileState,

                                onLogout = {
                                    selectedEventForDetails = null
                                    exploreViewModel.resetUserState()
                                    profileViewModel.clearInteractions()
                                    createViewModel.resetForm()
                                    manageViewModel.consumeFeedback()
                                    loginViewModel.logout()
                                    registerViewModel.resetState()
                                    destination = "login"
                                },

                                section = ProfileSection.valueOf(profileSectionName),

                                onSectionChange = {
                                    profileSectionName = it.name
                                },

                                onToggleSave = profileViewModel::toggleSave,
                                onToggleLike = profileViewModel::toggleLike,
                                onUpdateAvatarUri = profileViewModel::updateAvatarUri,
                                onUpdateCoverUri = profileViewModel::updateCoverUri,
                                onOpenEvent = { selectedEventForDetails = it },

                                onCreateEvent = {
                                    createViewModel.resetForm()
                                    tab = QadamTab.Create
                                },

                                onEditEvent = { event ->
                                    createViewModel.loadForEdit(event)
                                    tab = QadamTab.Create
                                },

                                onArchiveEvent = { event ->
                                    manageViewModel.archiveEvent(event, currentUid)
                                },

                                onRestoreEvent = { event ->
                                    manageViewModel.restoreEvent(event, currentUid)
                                },

                                onDeleteEvent = { event ->
                                    manageViewModel.deleteEvent(event, currentUid)
                                },

                                manageNotice = manageState.notice,
                                manageError = manageState.errorMessage,

                                onConsumeManageFeedback =
                                    manageViewModel::consumeFeedback
                            )

                        } else if (tab == QadamTab.Explore) {

                            ExploreScreen(
                                viewModel = exploreViewModel,
                                onOpenEvent = { selectedEventForDetails = it }
                            )

                        } else if (tab == QadamTab.Create) {

                            CreateEventScreen(
                                viewModel = createViewModel,
                                onSaved = {
                                    createViewModel.resetForm()
                                    tab = QadamTab.Profile
                                    profileSectionName =
                                        ProfileSection.MY_EVENTS.name
                                }
                            )

                        } else {

                            HomePlaceholderTab(label = tab.label)

                        }
                    }

                    // Bottom navigation.
                    QadamBottomBar(
                        selectedTab = tab,
                        onTabSelected = { tab = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    )
                }
            }

                val detailEvent = selectedEventForDetails
                AnimatedVisibility(
                    visible = detailEvent != null,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 })
                ) {
                    if (detailEvent != null) {
                        EventDetailsScreen(
                            event = detailEvent,
                            isBookmarked = detailEvent.id in profileState.savedIds,
                            isLiked = detailEvent.id in profileState.likedIds,
                            organizerLabel = if (detailEvent.ownerUid != null && detailEvent.ownerUid == currentUid) {
                                profileState.displayName
                            } else {
                                "Qadam Events"
                            },
                            onBack = { selectedEventForDetails = null },
                            onBookmarkToggle = { profileViewModel.toggleSave(detailEvent.id) },
                            onLikeToggle = { profileViewModel.toggleLike(detailEvent.id) },
                            onJoinToggle = { joined ->
                                analyticsRepository.logEvent(
                                    name = if (joined) "event_joined" else "event_unjoined",
                                    params = mapOf("category" to detailEvent.category)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Session is still resolving.
        else -> {
            AuthResolvingScreen()
        }
    }
}

@Composable
private fun AuthFlowScreen(
    isRegister: Boolean,
    loginState: AuthUiState,
    registerState: AuthUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onOpenRegister: () -> Unit,
    onOpenLogin: () -> Unit
) {
    BackHandler(enabled = isRegister) {
        onOpenLogin()
    }

    val entryProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entryProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.76f,
                stiffness = 165f
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val handleSocialClick: (String) -> Unit = { provider ->
        scope.launch {
            snackbarHostState.showSnackbar("$provider sign-in coming soon")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackgroundSlot()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .clipToBounds()
        ) {
            val density = LocalDensity.current
            val initialSlidePx = with(density) { (maxHeight * 0.65f).toPx() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(top = 6.dp, bottom = 0.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KineticAuthHeader(
                    isRegister = isRegister,
                    loginHeader = { line1Mod, line2Mod, sharedResources ->
                        LoginHeader(
                            topLineModifier = line1Mod,
                            bottomLineModifier = line2Mod,
                            sharedResources = sharedResources,
                            isModelActive = !isRegister
                        )
                    },
                    registerHeader = { line1Mod, line2Mod, sharedResources ->
                        RegistrationHeader(
                            topLineModifier = line1Mod,
                            bottomLineModifier = line2Mod,
                            sharedResources = sharedResources,
                            isModelActive = isRegister
                        )
                    }
                )

                AnimatedContent(
                    targetState = isRegister,
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .graphicsLayer {
                            val progress = entryProgress.value
                            translationY = (1f - progress) * initialSlidePx
                            alpha = (progress / 0.55f).coerceIn(0f, 1f)
                        },
                    transitionSpec = {
                        val enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.76f,
                                stiffness = Spring.StiffnessLow
                            ),
                            initialOffsetY = { fullHeight -> (fullHeight * 1.1f).toInt() }
                        ) + fadeIn(
                            animationSpec = tween(durationMillis = 480, delayMillis = 120)
                        )
                        val exit = slideOutVertically(
                            animationSpec = tween(
                                durationMillis = 420,
                                easing = FastOutSlowInEasing
                            ),
                            targetOffsetY = { fullHeight -> (fullHeight * 1.1f).toInt() }
                        ) + fadeOut(
                            animationSpec = tween(durationMillis = 300)
                        )
                        (enter togetherWith exit).using(
                            SizeTransform(
                                clip = false,
                                sizeAnimationSpec = { _, _ ->
                                    tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                }
                            )
                        )
                    },
                    label = "auth-form-card"
                ) { showRegister ->
                    if (showRegister) {
                        RegisterFormCard(
                            state = registerState,
                            onRegister = onRegister,
                            onOpenLogin = onOpenLogin,
                            onSocialClick = handleSocialClick
                        )
                    } else {
                        LoginFormCard(
                            state = loginState,
                            onLogin = onLogin,
                            onOpenRegister = onOpenRegister,
                            onSocialClick = handleSocialClick
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun AuthResolvingScreen() {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QadamAuthBackground),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun HomePlaceholderTab(label: String) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Coming soon",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
