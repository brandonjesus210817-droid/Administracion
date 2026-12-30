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

private val LightColorScheme = lightColorScheme(
    primary = CelBluePrimary,
    onPrimary = Color.White,
    primaryContainer = CelBlueContainer,
    onPrimaryContainer = CelNavyDeep,
    secondary = EsdTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = EsdTealContainer,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = SolderAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SolderAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusCancelledColor,
    onError = Color.White,
    errorContainer = StatusCancelledBg,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = CelBluePrimaryDark,
    onPrimary = Color(0xFF00344E),
    primaryContainer = CelBlueContainerDark,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = EsdTealLight,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = EsdTealContainerDark,
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = SolderAmberLight,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = SolderAmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CelFixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
