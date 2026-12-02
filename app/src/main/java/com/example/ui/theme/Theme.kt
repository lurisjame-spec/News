package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GlassDarkColorScheme = darkColorScheme(
    primary = CyanGlassAccent,
    onPrimary = DeepObsidian,
    primaryContainer = SlateNavy,
    onPrimaryContainer = GlassTextPrimary,
    secondary = AmberSaffronAccent,
    onSecondary = DeepObsidian,
    secondaryContainer = MidnightIndigo,
    onSecondaryContainer = GlassTextPrimary,
    tertiary = EmeraldBurmaAccent,
    onTertiary = DeepObsidian,
    background = DeepObsidian,
    onBackground = GlassTextPrimary,
    surface = MidnightIndigo,
    onSurface = GlassTextPrimary,
    surfaceVariant = SlateNavy,
    onSurfaceVariant = GlassTextSecondary,
    outline = GlassBorderBright,
    error = RoseAlertAccent,
    onError = DeepObsidian
)

@Composable
fun BurmaNewsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GlassDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
