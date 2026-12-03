package com.argithupash.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GhAccentBlue,
    onPrimary = Color(0xFF061B36),
    primaryContainer = Color(0xFF132D4E),
    onPrimaryContainer = GhAccentBlue,
    secondary = GhAccentGreen,
    onSecondary = Color(0xFF04260D),
    secondaryContainer = Color(0xFF12341C),
    onSecondaryContainer = GhAccentGreen,
    tertiary = GhAccentPurple,
    background = GhDarkBg,
    onBackground = GhDarkTextPrimary,
    surface = GhDarkSurface,
    onSurface = GhDarkTextPrimary,
    surfaceVariant = GhDarkSurfaceVariant,
    onSurfaceVariant = GhDarkTextSecondary,
    outline = GhDarkBorder,
    error = GhAccentRed,
    onError = Color.White
)

@Composable
fun ArGithuPashTheme(
    content: @Composable () -> Unit
) {
    // Default GitHub-style dark theme for developer ergonomics
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
