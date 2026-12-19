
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
import androidx.compose.ui.text.font.FontStyle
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

// WELCOME uses the genuine static alumni_sans_sc_blackitalic.ttf face
// (verified: "Alumni Sans SC Black Italic", usWeightClass = 900, non-variable),
// registered exactly as Black + Italic. No synthesis, skew, or substitution.
private val WelcomeFamily = FontFamily(
    Font(R.font.alumni_sans_sc_blackitalic, FontWeight.Black, FontStyle.Italic)
)

private val LoginRed = Color(0xFFB12629)

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (String, String) -> Unit,
    onOpenRegister: () -> Unit,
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
                LoginHeader(
                    modifier = Modifier.fillMaxWidth()
                )

                LoginFormCard(
                    state = state,
                    onLogin = onLogin,
                    onOpenRegister = onOpenRegister,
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
fun LoginFormCard(
    state: AuthUiState,
    onLogin: (String, String) -> Unit,
    onOpenRegister: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") onSocialClick: (String) -> Unit = {}
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    AuthCard(modifier = modifier) {
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email address",
            iconRes = R.drawable.ic_email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            enabled = !state.isLoading
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AuthTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                iconRes = R.drawable.ic_lock,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                password = true,
                enabled = !state.isLoading
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Forgot password?",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .clickable(enabled = !state.isLoading) { }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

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
            onClick = { onLogin(email.trim(), password) },
            isLoading = state.isLoading,
            label = "Sign in"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Don't have an account?",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "Register",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = Color.White,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable(onClick = onOpenRegister)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun LoginHeader(
    modifier: Modifier = Modifier,
    topLineModifier: Modifier = Modifier,
    bottomLineModifier: Modifier = Modifier,
    sharedResources: Auth3DModelResources? = null,
    isModelActive: Boolean = true
) {
    val resources = sharedResources ?: rememberAuth3DModelResources()

    // Responsive 365dp reference scaling preserving original Figma proportions:
    // welcome_app.glb replaces red WELCOME (top-start), coming_soon_app.glb replaces
    // white COMING SOON (right-aligned beneath it), falling back to styled text if needed.
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val referenceWidth = 365f
        val scale = (maxWidth.value / referenceWidth).coerceIn(0.72f, 1f)

        val welcomeFontSize = (120f * scale).sp
        val comingFontSize = (88f * scale).sp
        val welcomeLineHeight = (108f * scale).sp
        val comingLineHeight = (80f * scale).sp

        val comingOffsetY = (138f * scale).dp
        val headerHeight = (295f * scale).dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
        ) {
            AuthHeaderModel3D(
                assetPath = "models/welcome_app.glb",
                isActive = isModelActive,
                resources = resources,
                fallbackAlignment = Alignment.CenterStart,
                targetFill = 0.96,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(0.95f)
                    .height((142f * scale).dp)
                    .padding(start = 4.dp)
                    .offset(y = (22f * scale).dp)
                    .then(topLineModifier),
                fallbackContent = {
                    Text(
                        text = "WELCOME",
                        fontFamily = WelcomeFamily,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = welcomeFontSize,
                        lineHeight = welcomeLineHeight,
                        color = LoginRed,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
            AuthHeaderModel3D(
                assetPath = "models/coming_soon_app.glb",
                isActive = isModelActive,
                resources = resources,
                fallbackAlignment = Alignment.CenterEnd,
                targetFill = 0.96,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth(0.94f)
                    .height((130f * scale).dp)
                    .padding(end = 4.dp)
                    .offset(y = comingOffsetY)
                    .then(bottomLineModifier),
                fallbackContent = {
                    Text(
                        text = "COMING SOON",
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = AlumniSansSc,
                        fontWeight = FontWeight.Bold,
                        fontSize = comingFontSize,
                        lineHeight = comingLineHeight,
                        color = Color.White,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@androidx.compose.runtime.Composable
fun LoginScreenPreview() {
    androidx.compose.material3.MaterialTheme {
        LoginScreen(
            state = AuthUiState(),
            onLogin = { _, _ -> },
            onOpenRegister = {}
        )
    }
}
