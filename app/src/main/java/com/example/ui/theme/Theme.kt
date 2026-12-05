package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CodeGenesisColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightNavy,
    primaryContainer = CobaltBlue.copy(alpha = 0.24f),
    onPrimaryContainer = ElectricCyan,
    secondary = CyanGlow,
    onSecondary = MidnightNavy,
    secondaryContainer = IndigoAccent.copy(alpha = 0.22f),
    onSecondaryContainer = CyanGlow,
    tertiary = EmeraldSuccess,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepSlateNavy,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = DeepSlateNavy,
    surfaceContainer = SurfaceNavy,
    surfaceContainerHigh = ElevatedNavy,
    outline = BorderNavy,
    outlineVariant = BorderNavy.copy(alpha = 0.6f),
    error = CoralError,
    onError = MidnightNavy
)

val CodeGenesisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CodeGenesisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CodeGenesisColorScheme,
        typography = CodeGenesisTypography,
        shapes = CodeGenesisShapes,
        content = content
    )
}
