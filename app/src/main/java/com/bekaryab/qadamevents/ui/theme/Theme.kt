package com.bekaryab.qadamevents.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = QadamPurple,
    onPrimary = Color.White,
    secondary = QadamNavy,
    onSecondary = Color.White,
    tertiary = QadamGreen,
    onTertiary = Color.White,
    background = QadamBackground,
    onBackground = QadamNavy,
    surface = Color.White,
    onSurface = QadamNavy,
    surfaceVariant = QadamWarmCardBg,
    onSurfaceVariant = QadamMutedText,
    outline = QadamBorder,
    error = QadamError,
    onError = Color.White
)

@Composable
fun QadamEventsTheme(
    content: @Composable () -> Unit
) {
    // Explicitly locked to LightColorScheme to match the app's cyan/navy brand
    // palette and prevent system dark mode from inverting dialog/picker contrast.
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}