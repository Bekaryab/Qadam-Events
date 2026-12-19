
package com.bekaryab.qadamevents.ui.auth

import android.graphics.BlurMaskFilter
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bekaryab.qadamevents.R
import com.bekaryab.qadamevents.ui.theme.AlumniSansSc
import com.bekaryab.qadamevents.ui.theme.QadamAuthBackground
import com.bekaryab.qadamevents.ui.theme.QadamAuthCardBg
import com.bekaryab.qadamevents.ui.theme.QadamAuthMuted
import com.bekaryab.qadamevents.ui.theme.QadamBorder
import com.bekaryab.qadamevents.ui.theme.QadamGreen
import com.bekaryab.qadamevents.ui.theme.QadamPurple
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Shared auth design-system values (backed by WCAG AA accessible theme tokens).
val OuterBackground = QadamAuthBackground
val CardBackground = QadamAuthCardBg
val Purple = QadamPurple
val Green = QadamGreen
val Muted = QadamAuthMuted
val BorderGray = QadamBorder
val SocialGray = Color(0xFFD9D9D9)
val DarkGray = Color(0xFF333333)
val AuthTextDark = Color(0xFF1A1D26)
val AuthButtonDark = Color(0xFF1B202D)
val AuthOutlineGray = Color(0xFFDADCE0)

/**
 * Default Qadam Events Auth background drawable (`res/drawable-nodpi/auth_background.jpg`).
 * Replace this resource reference if you want to swap in a different photo.
 */
@DrawableRes
val AUTH_BACKGROUND_RES: Int? = R.drawable.auth_background

/**
 * Dedicated edge-to-edge background slot for Login & Register screens.
 *
 * Replaces the old solid `#BFE0E1` background so you can drop any custom photo behind
 * both the transparent 3D `.glb` headers and the bottom-anchored auth sheet.
 */
@Composable
fun AuthBackgroundSlot(
    @DrawableRes backgroundResId: Int? = AUTH_BACKGROUND_RES,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (backgroundResId != null) {
            Image(
                painter = painterResource(id = backgroundResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle edge scrim keeps the 3D headers and transparent bottom controls legible.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.10f),
                            0.35f to Color.Transparent,
                            0.55f to Color.Transparent,
                            0.78f to Color.Black.copy(alpha = 0.24f),
                            1.0f to Color.Black.copy(alpha = 0.46f)
                        )
                    )
            )
        } else {
            // Clean, neutral transparent-ready canvas until an image drawable is supplied.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFFF4F6F8),
                            0.55f to Color(0xFFECEFF3),
                            1.0f to Color(0xFFE3E8EE)
                        )
                    )
            )
        }
    }
}
val GrayShadow = Color(0xFF9E9E9E).copy(alpha = 0.45f)

/**
 * Reusable Figma "Inner Shadow" effect for rounded rectangles, implemented with
 * native Android blur ([BlurMaskFilter]) inside [drawWithCache].
 *
 * A blurred copy of the shape is drawn on an offscreen layer and its interior is
 * punched out, leaving only a soft inset rim along the inner edges. The center
 * stays untouched, and the effect is fully independent from any outer drop
 * shadow applied via [shadow].
 */
fun Modifier.roundedInnerShadow(
    radius: Dp,
    color: Color = Color.Black.copy(alpha = 0.22f),
    blur: Dp = 6.dp,
    spread: Dp = 2.dp,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 2.dp
): Modifier = this.drawWithCache {
    val radiusPx = radius.toPx()
    val blurPx = blur.toPx()
    val spreadPx = spread.toPx()
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    val shadowPaint = Paint().apply {
        this.color = color
        asFrameworkPaint().maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }
    val erasePaint = Paint().apply { blendMode = BlendMode.Clear }
    val layerPaint = Paint()
    onDrawWithContent {
        drawContent()
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(Offset.Zero, size), layerPaint)
            canvas.drawRoundRect(
                left = -spreadPx + dx,
                top = -spreadPx + dy,
                right = size.width + spreadPx + dx,
                bottom = size.height + spreadPx + dy,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = shadowPaint
            )
            canvas.drawRoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = erasePaint
            )
            canvas.restore()
        }
    }
}

/** Transparent bottom-anchored auth form container shared by Login and Register. */
@Composable
fun AuthCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/**
 * Shared staggered, elastic ("rubber-band") kinetic header transition between
 * Login (`WELCOME` / `COMING SOON`) and Register (`FIND YOUR` / `LIFE PATH`).
 *
 * Outgoing and incoming top/bottom lines animate independently with ~95-105ms
 * stagger delays, velocity-driven horizontal stretch/compression, and directional
 * skew so each line snaps into place with rubber-band elasticity.
 */
@Composable
fun KineticAuthHeader(
    isRegister: Boolean,
    loginHeader: @Composable (
        line1Modifier: Modifier,
        line2Modifier: Modifier,
        sharedResources: Auth3DModelResources?
    ) -> Unit,
    registerHeader: @Composable (
        line1Modifier: Modifier,
        line2Modifier: Modifier,
        sharedResources: Auth3DModelResources?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val sharedResources = rememberAuth3DModelResources()
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val density = LocalDensity.current
        val availableInnerWidthDp = (maxWidth - 24.dp).coerceAtLeast(1.dp)
        val scale = (availableInnerWidthDp.value / 365f).coerceIn(0.72f, 1f)
        val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val offscreenPx = widthPx * 1.25f

        val loginHeaderHeight = (240f * scale).dp
        val registerHeaderHeight = (196f * scale).dp
        val containerHeight by animateDpAsState(
            targetValue = if (isRegister) registerHeaderHeight else loginHeaderHeight,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 160f
            ),
            label = "auth-header-height"
        )

        val loginTopX = remember { Animatable(if (isRegister) -offscreenPx else 0f) }
        val loginBottomX = remember { Animatable(if (isRegister) -offscreenPx else 0f) }
        val regTopX = remember { Animatable(if (isRegister) 0f else offscreenPx) }
        val regBottomX = remember { Animatable(if (isRegister) 0f else offscreenPx) }

        var settledFirstFrame by remember { mutableStateOf(false) }

        LaunchedEffect(isRegister) {
            if (!settledFirstFrame) {
                settledFirstFrame = true
                if (isRegister) {
                    loginTopX.snapTo(-offscreenPx)
                    loginBottomX.snapTo(-offscreenPx)
                    regTopX.snapTo(0f)
                    regBottomX.snapTo(0f)
                } else {
                    loginTopX.snapTo(0f)
                    loginBottomX.snapTo(0f)
                    regTopX.snapTo(offscreenPx)
                    regBottomX.snapTo(offscreenPx)
                }
                return@LaunchedEffect
            }

            // Deliberate, visible elastic spring (~650-800ms settle).
            val rubberSpring = spring<Float>(
                dampingRatio = 0.72f,
                stiffness = 160f
            )

            if (isRegister) {
                if (!regTopX.isRunning && regTopX.value <= 0f) {
                    regTopX.snapTo(offscreenPx)
                    regBottomX.snapTo(offscreenPx)
                }
                coroutineScope {
                    launch { loginTopX.animateTo(-offscreenPx, rubberSpring) }
                    launch {
                        delay(175L)
                        loginBottomX.animateTo(-offscreenPx, rubberSpring)
                    }
                    launch {
                        delay(140L)
                        regTopX.animateTo(0f, rubberSpring)
                    }
                    launch {
                        delay(325L) // 140ms + 185ms stagger after FIND YOUR
                        regBottomX.animateTo(0f, rubberSpring)
                    }
                }
            } else {
                if (!loginTopX.isRunning && loginTopX.value >= 0f) {
                    loginTopX.snapTo(-offscreenPx)
                    loginBottomX.snapTo(-offscreenPx)
                }
                coroutineScope {
                    launch { regTopX.animateTo(offscreenPx, rubberSpring) }
                    launch {
                        delay(175L)
                        regBottomX.animateTo(offscreenPx, rubberSpring)
                    }
                    launch {
                        delay(140L)
                        loginTopX.animateTo(0f, rubberSpring)
                    }
                    launch {
                        delay(325L) // 140ms + 185ms stagger after WELCOME
                        loginBottomX.animateTo(0f, rubberSpring)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight)
                .padding(horizontal = 12.dp)
        ) {
            loginHeader(
                Modifier.rubberBandMotion(loginTopX, widthPx),
                Modifier.rubberBandMotion(loginBottomX, widthPx),
                sharedResources
            )
            registerHeader(
                Modifier.rubberBandMotion(regTopX, widthPx),
                Modifier.rubberBandMotion(regBottomX, widthPx),
                sharedResources
            )
        }
    }
}

private fun Modifier.rubberBandMotion(
    anim: Animatable<Float, AnimationVector1D>,
    referenceWidthPx: Float
): Modifier = this
    .graphicsLayer {
        val peakRef = (referenceWidthPx * 2.15f).coerceAtLeast(1f)
        val speedFactor = (abs(anim.velocity) / peakRef).coerceIn(0f, 1f)

        translationX = anim.value
        scaleX = 1f + 0.10f * speedFactor
        scaleY = 1f - 0.06f * speedFactor
    }
    .drawWithContent {
        val vel = anim.velocity
        val peakRef = (referenceWidthPx * 2.15f).coerceAtLeast(1f)
        val speedFactor = (abs(vel) / peakRef).coerceIn(0f, 1f)
        // Subtle ~5.5 degree horizontal shear trailing opposite to travel.
        val skewFactor = if (vel >= 0f) 0.092f * speedFactor else -0.092f * speedFactor
        if (abs(skewFactor) > 0.001f) {
            val cy = size.height * 0.5f
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.translate(0f, cy)
                canvas.skew(skewFactor, 0f)
                canvas.translate(0f, -cy)
                drawContent()
                canvas.restore()
            }
        } else {
            drawContent()
        }
    }

/** White auth input field shared by the Login and Register pages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    @DrawableRes iconRes: Int? = null,
    imeAction: ImeAction = ImeAction.Default,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isLabelFloating = isFocused || value.isNotEmpty()
    val labelFontSizeSp by animateFloatAsState(
        targetValue = if (isLabelFloating) 12f else 16.5f,
        animationSpec = tween(durationMillis = 150),
        label = "auth-field-label-size"
    )

    var passwordVisible by remember(password) { mutableStateOf(false) }

    val visualTransformation = if (password && !passwordVisible) {
        PasswordVisualTransformation()
    } else {
        VisualTransformation.None
    }

    val fieldShape = RoundedCornerShape(14.dp)
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Purple,
        unfocusedBorderColor = Color.White.copy(alpha = 0.85f),
        focusedContainerColor = Color.White.copy(alpha = 0.96f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.93f),
        focusedLabelColor = Purple,
        unfocusedLabelColor = Muted,
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        cursorColor = Purple
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(
                minWidth = OutlinedTextFieldDefaults.MinWidth,
                minHeight = OutlinedTextFieldDefaults.MinHeight
            ),
        enabled = enabled,
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            color = Color.Black
        ),
        cursorBrush = SolidColor(Purple),
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = true,
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                label = {
                    Text(
                        text = label,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = labelFontSizeSp.sp,
                        lineHeight = (labelFontSizeSp + 3f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = iconRes?.let { res ->
                    {
                        Icon(
                            painter = painterResource(id = res),
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                trailingIcon = if (password) {
                    {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            enabled = enabled,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = if (passwordVisible) {
                                        "Hide password"
                                    } else {
                                        "Show password"
                                    }
                                }
                        ) {
                            PasswordEyeIcon(
                                visible = passwordVisible,
                                tint = Muted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                colors = colors,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = fieldShape
                    )
                }
            )
        }
    )
}

@Composable
private fun PasswordEyeIcon(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.6.dp.toPx()
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            cubicTo(w * 0.25f, h * 0.18f, w * 0.75f, h * 0.18f, w * 0.92f, h * 0.50f)
            cubicTo(w * 0.75f, h * 0.82f, w * 0.25f, h * 0.82f, w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(path = eyePath, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = stroke
        )
        if (!visible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Primary CTA button shared by auth pages. */
@Composable
fun SubmitButton(
    onClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    label: String = "SUBMIT",
    fontSize: TextUnit = 16.sp,
    letterSpacing: TextUnit = 0.2.sp,
    containerColor: Color = AuthButtonDark
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(14.dp),
                clip = false,
                spotColor = Color(0x33000000),
                ambientColor = Color(0x33000000)
            ),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, containerColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = containerColor.copy(alpha = 0.7f),
            disabledContentColor = Color.White
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = label,
                fontFamily = FontFamily.SansSerif,
                fontSize = fontSize,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = letterSpacing,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.45f)
        )
        Text(
            text = "OR",
            modifier = Modifier.padding(horizontal = 14.dp),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.90f),
            textAlign = TextAlign.Center
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = Color.White.copy(alpha = 0.45f)
        )
    }
}

/**
 * Prominent top quick-auth buttons (Google first, then Facebook) modeled after clean
 * stacked outlined pill/rounded buttons for fast one-tap onboarding.
 */
@Composable
fun QuickAuthButtons(
    onGoogleClick: () -> Unit,
    onFacebookClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickAuthButton(
            iconRes = R.drawable.ic_google,
            contentDescription = "Google",
            label = "Continue with Google",
            enabled = enabled,
            onClick = onGoogleClick
        )
        QuickAuthButton(
            iconRes = R.drawable.ic_facebook,
            contentDescription = "Facebook",
            label = "Continue with Facebook",
            enabled = enabled,
            onClick = onFacebookClick
        )
    }
}

@Composable
private fun QuickAuthButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                color = AuthTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SocialButtonsRow() {
    QuickAuthButtons(
        onGoogleClick = {},
        onFacebookClick = {}
    )
}
