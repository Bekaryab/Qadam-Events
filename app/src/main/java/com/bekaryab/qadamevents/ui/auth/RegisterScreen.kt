
package com.bekaryab.qadamevents.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import kotlinx.coroutines.launch

private val AlumniSansSC = FontFamily(
    Font(R.font.alumni_sans_sc_black)
)

// Header-specific families using exact existing resources, per Figma spec.
private val FindYourFamily = FontFamily(
    Font(R.font.alumni_sans_sc_black, FontWeight.Black)
)
private val LifePathFamily = FontFamily(
    Font(R.font.alumni_sans_sc_extrabold, FontWeight.ExtraBold)
)

@Composable
fun RegisterScreen(
    state: AuthUiState,
    onRegister: (String, String, String) -> Unit,
    onOpenLogin: () -> Unit,
    onSocialClick: (String) -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        AuthBackgroundSlot()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RegistrationHeader(
                    modifier = Modifier.fillMaxWidth()
                )

                RegisterFormCard(
                    state = state,
                    onRegister = onRegister,
                    onOpenLogin = onOpenLogin,
                    onSocialClick = { provider ->
                        onSocialClick(provider)
                        scope.launch {
                            snackbarHostState.showSnackbar("$provider sign-in coming soon")
                        }
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
fun RegisterFormCard(
    state: AuthUiState,
    onRegister: (String, String, String) -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onSocialClick: (String) -> Unit = {}
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    AuthCard(modifier = modifier) {
        QuickAuthButtons(
            onGoogleClick = { onSocialClick("Google") },
            onFacebookClick = { onSocialClick("Facebook") },
            enabled = !state.isLoading
        )

        OrDivider()

        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email address",
            iconRes = R.drawable.ic_email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            enabled = !state.isLoading
        )

        AuthTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            iconRes = R.drawable.ic_lock,
            password = true,
            imeAction = ImeAction.Done,
            enabled = !state.isLoading
        )

        if (state.errorMessage != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFEBEE).copy(alpha = 0.95f)
            ) {
                Text(
                    text = state.errorMessage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = Color(0xFFB3261E),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        SubmitButton(
            onClick = {
                onRegister(email.trim(), password, password)
            },
            isLoading = state.isLoading,
            label = "Create an account"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account?",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "Sign in",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = Color.White,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable(onClick = onOpenLogin)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun RegistrationHeader(
    modifier: Modifier = Modifier,
    topLineModifier: Modifier = Modifier,
    bottomLineModifier: Modifier = Modifier,
    sharedResources: Auth3DModelResources? = null,
    isModelActive: Boolean = true
) {
    val resources = sharedResources ?: rememberAuth3DModelResources()

    // Responsive 365dp reference scaling preserving original Figma proportions:
    // find_your_app.glb replaces white FIND YOUR (full-width upper layer),
    // life_path_app.glb replaces purple LIFE PATH (lower right overlapping layer),
    // with styled text fallback if 3D initialization fails.
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val referenceWidth = 365f
        val scale = (maxWidth.value / referenceWidth).coerceIn(0.72f, 1f)

        val findFontSize = (120f * scale).sp
        val lifeFontSize = (96f * scale).sp
        val findLineHeight = (112f * scale).sp
        val lifeLineHeight = (115f * scale).sp

        val lifeOffsetY = (58f * scale).dp
        val headerHeight = (196f * scale).dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
        ) {
            AuthHeaderModel3D(
                assetPath = "models/find_your_app.glb",
                isActive = isModelActive,
                resources = resources,
                fallbackAlignment = Alignment.CenterStart,
                targetFill = 0.92,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(0.95f)
                    .height((108f * scale).dp)
                    .offset(y = (6f * scale).dp)
                    .then(topLineModifier),
                fallbackContent = {
                    Text(
                        text = "FIND YOUR",
                        fontFamily = FindYourFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = findFontSize,
                        lineHeight = findLineHeight,
                        color = Color.White,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
            AuthHeaderModel3D(
                assetPath = "models/life_path_app.glb",
                isActive = isModelActive,
                resources = resources,
                fallbackAlignment = Alignment.CenterEnd,
                targetFill = 0.92,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth(0.76f)
                    .height((96f * scale).dp)
                    .offset(y = lifeOffsetY)
                    .then(bottomLineModifier),
                fallbackContent = {
                    Text(
                        text = "LIFE PATH",
                        fontFamily = LifePathFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = lifeFontSize,
                        lineHeight = lifeLineHeight,
                        color = Purple,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
    }
}
