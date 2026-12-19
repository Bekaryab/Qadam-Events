
package com.bekaryab.qadamevents.ui.explore

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamError
import com.bekaryab.qadamevents.ui.theme.QadamMutedText
import com.bekaryab.qadamevents.ui.theme.QadamNavy
import com.bekaryab.qadamevents.ui.theme.QadamPurple
import kotlinx.coroutines.delay

private val LocationNavy = QadamNavy
private val LocationMuted = QadamMutedText

@Composable
fun ExploreLocationHeader(
    viewModel: ExploreViewModel,
    query: String,
    searchExpanded: Boolean,
    hasUnreadNotifications: Boolean,
    onQueryChange: (String) -> Unit,
    onSearchToggle: () -> Unit,
    onSearchCloseOrClear: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val locationState by viewModel.locationUiState.collectAsStateWithLifecycle()

    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var permissionRequestedCount by rememberSaveable { mutableStateOf(0) }

    // Request fine or coarse location; proceed as soon as either is granted.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        permissionDenied = !granted

        if (granted) {
            viewModel.requestCurrentCity()
        } else {
            viewModel.clearLocationFilter()
        }
    }

    fun requestLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            permissionDenied = false
            viewModel.requestCurrentCity()
        } else if (permissionDenied && permissionRequestedCount >= 2) {
            // Permission was repeatedly denied; send user to app settings directly.
            val settingsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            context.startActivity(settingsIntent)
        } else {
            permissionDenied = false
            permissionRequestedCount += 1
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            delay(140)
            focusRequester.requestFocus()
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (searchExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 380f
        ),
        label = "explore-search-stretch"
    )

    val locationLabel = when (val state = locationState) {
        ExploreLocationUiState.Idle ->
            "Use my location"

        ExploreLocationUiState.Loading ->
            "Detecting location..."

        is ExploreLocationUiState.Success ->
            state.city

        is ExploreLocationUiState.Error ->
            "Location unavailable"
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            val slideDistancePx = with(density) { 44.dp.toPx() }
            val sideAlpha = (1f - expandProgress * 1.45f).coerceIn(0f, 1f)
            val controlsActive = expandProgress < 0.2f

            // Left header + Notification button: smoothly fade and slide left as search stretches.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 56.dp)
                    .graphicsLayer {
                        alpha = sideAlpha
                        translationX = -expandProgress * slideDistancePx
                        val s = 1f - 0.05f * expandProgress
                        scaleX = s
                        scaleY = s
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Explore",
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        color = LocationNavy,
                        maxLines = 1
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = controlsActive, onClick = ::requestLocation)
                                .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_place),
                                contentDescription = "Location",
                                tint = if (locationState is ExploreLocationUiState.Success) {
                                    QadamPurple
                                } else {
                                    LocationNavy
                                },
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = locationLabel,
                                fontFamily = AlumniSansSc,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                color = if (locationState is ExploreLocationUiState.Success) {
                                    QadamPurple
                                } else {
                                    LocationNavy
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            if (locationState is ExploreLocationUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = LocationNavy
                                )
                            } else {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_expand_more),
                                    contentDescription = "Detect location",
                                    tint = LocationMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (locationState is ExploreLocationUiState.Success) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = controlsActive) {
                                        viewModel.clearLocationFilter()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    fontFamily = AlumniSansSc,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = LocationMuted
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.size(48.dp)) {
                    IconButton(
                        onClick = onNotificationClick,
                        enabled = controlsActive,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White, CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_notifications),
                            contentDescription = "Notifications",
                            tint = LocationNavy,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (hasUnreadNotifications) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 11.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(QadamPurple)
                        )
                    }
                }
            }

            // Right-anchored search button stretching smoothly leftward into a full search bar.
            val searchPillWidth = lerp(48.dp, maxWidth, expandProgress)
            val searchPillRadius = lerp(24.dp, 16.dp, expandProgress)

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(searchPillWidth)
                    .height(48.dp),
                shape = RoundedCornerShape(searchPillRadius),
                color = Color.White,
                shadowElevation = if (expandProgress > 0.1f) 4.dp else 0.dp
            ) {
                if (expandProgress < 0.18f && !searchExpanded) {
                    IconButton(
                        onClick = onSearchToggle,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.tab_explore_search),
                            contentDescription = "Search events",
                            tint = LocationNavy,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    val inputAlpha = ((expandProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.tab_explore_search),
                            contentDescription = null,
                            tint = if (query.isNotBlank()) QadamPurple else LocationMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { alpha = inputAlpha }
                        ) {
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(QadamPurple),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { keyboardController?.hide() }
                                ),
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = LocationNavy
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search events, cities, topics...",
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 14.5.sp,
                                            lineHeight = 20.sp,
                                            color = LocationMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                        IconButton(
                            onClick = onSearchCloseOrClear,
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { alpha = inputAlpha }
                        ) {
                            Text(
                                text = "×",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 22.sp,
                                color = LocationMuted
                            )
                        }
                    }
                }
            }
        }

        val errorMessage = when {
            permissionDenied ->
                "Location permission denied. Tap above to allow access or open Settings."

            locationState is ExploreLocationUiState.Error ->
                (locationState as ExploreLocationUiState.Error).message

            else -> null
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = errorMessage,
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = QadamError
            )
        }
    }
}
