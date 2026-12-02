package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightUbuntuMyanmarColorScheme = lightColorScheme(
    primary = BurmaTeal,
    onPrimary = Color.White,
    primaryContainer = BurmaTealContainer,
    onPrimaryContainer = Color(0xFF001F27),
    secondary = UbuntuOrange,
    onSecondary = Color.White,
    secondaryContainer = UbuntuOrangeContainer,
    onSecondaryContainer = Color(0xFF3A0B00),
    tertiary = BurmaEmerald,
    onTertiary = Color.White,
    tertiaryContainer = BurmaEmeraldContainer,
    onTertiaryContainer = Color(0xFF002111),
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = InkOutline,
    error = MaterialError,
    onError = Color.White
)

private val DarkUbuntuMyanmarColorScheme = darkColorScheme(
    primary = BurmaTealLight,
    onPrimary = Color(0xFF003640),
    primaryContainer = Color(0xFF004E5C),
    onPrimaryContainer = BurmaTealContainer,
    secondary = UbuntuOrangeDark,
    onSecondary = Color(0xFF4F1700),
    secondaryContainer = Color(0xFF7D2700),
    onSecondaryContainer = UbuntuOrangeContainer,
    tertiary = Color(0xFF7BDCA6),
    onTertiary = Color(0xFF003820),
    background = UbuntuDarkBackground,
    onBackground = UbuntuDarkText,
    surface = UbuntuDarkSurface,
    onSurface = UbuntuDarkText,
    surfaceVariant = UbuntuDarkSurfaceVariant,
    onSurfaceVariant = UbuntuDarkTextSecondary,
    outline = UbuntuDarkOutline,
    error = MaterialErrorDark,
    onError = Color(0xFF690005)
)

@Composable
fun BurmaNewsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkUbuntuMyanmarColorScheme else LightUbuntuMyanmarColorScheme,
        typography = AppTypography,
        content = content
    )
}
