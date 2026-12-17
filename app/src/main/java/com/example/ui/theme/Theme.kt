package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EditorialLightColorScheme = lightColorScheme(
    primary = EditorialCrimson,
    onPrimary = Color.White,
    primaryContainer = EditorialCrimsonContainer,
    onPrimaryContainer = Color(0xFF55110B),
    secondary = EditorialNavy,
    onSecondary = Color.White,
    secondaryContainer = EditorialNavyContainer,
    onSecondaryContainer = Color(0xFF0F2138),
    tertiary = BurmaEmerald,
    onTertiary = Color.White,
    tertiaryContainer = BurmaEmeraldContainer,
    onTertiaryContainer = Color(0xFF053822),
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = InkOutline,
    outlineVariant = InkOutline,
    error = MaterialError,
    onError = Color.White
)

private val EditorialDarkColorScheme = darkColorScheme(
    primary = EditorialCrimsonLight,
    onPrimary = Color(0xFF4F0E0A),
    primaryContainer = Color(0xFF6B1812),
    onPrimaryContainer = EditorialCrimsonContainer,
    secondary = EditorialNavyLight,
    onSecondary = Color(0xFF0F2640),
    secondaryContainer = Color(0xFF1F3857),
    onSecondaryContainer = EditorialNavyContainer,
    tertiary = Color(0xFF6CE9A6),
    onTertiary = Color(0xFF053822),
    background = UbuntuDarkBackground,
    onBackground = UbuntuDarkText,
    surface = UbuntuDarkSurface,
    onSurface = UbuntuDarkText,
    surfaceVariant = UbuntuDarkSurfaceVariant,
    onSurfaceVariant = UbuntuDarkTextSecondary,
    outline = UbuntuDarkOutline,
    outlineVariant = UbuntuDarkOutline,
    error = MaterialErrorDark,
    onError = Color(0xFF550D09)
)

val EditorialShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun BurmaNewsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EditorialDarkColorScheme else EditorialLightColorScheme,
        typography = AppTypography,
        shapes = EditorialShapes,
        content = content
    )
}
