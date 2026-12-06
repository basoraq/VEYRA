package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VeyraDarkColorScheme = darkColorScheme(
    primary = VeyraPrimary,
    onPrimary = VeyraOnPrimary,
    primaryContainer = VeyraPrimaryContainer,
    onPrimaryContainer = VeyraText,
    secondary = VeyraSecondary,
    onSecondary = VeyraOnPrimary,
    secondaryContainer = VeyraSurfaceElevated,
    onSecondaryContainer = VeyraText,
    tertiary = VeyraTertiary,
    onTertiary = VeyraOnPrimary,
    background = VeyraBackground,
    onBackground = VeyraText,
    surface = VeyraSurface,
    onSurface = VeyraText,
    surfaceVariant = VeyraSurfaceElevated,
    onSurfaceVariant = VeyraTextMuted,
    surfaceContainerLow = VeyraSurfaceContainer,
    surfaceContainer = VeyraSurface,
    surfaceContainerHigh = VeyraSurfaceElevated,
    outline = VeyraOutline,
    outlineVariant = VeyraOutlineSubtle,
    error = VeyraError,
    onError = VeyraBackground
)

private val VeyraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VeyraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VeyraDarkColorScheme,
        typography = VeyraTypography,
        shapes = VeyraShapes,
        content = content
    )
}
