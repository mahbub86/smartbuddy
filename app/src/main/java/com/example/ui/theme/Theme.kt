package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorErrorInk = androidx.compose.ui.graphics.Color(0xFF7F1D1D)

private val DaylightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = CobaltOnPrimary,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = CyanSecondary,
    onSecondary = CyanOnSecondary,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanOnContainer,
    tertiary = IndigoTertiary,
    onTertiary = CobaltOnPrimary,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = IndigoOnContainer,
    background = DaylightBackground,
    onBackground = InkOnSurface,
    surface = DaylightSurface,
    onSurface = InkOnSurface,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineVariant,
    error = CrimsonError,
    onError = CobaltOnPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = ColorErrorInk
)

val SmartBuddyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartBuddyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DaylightColorScheme,
        typography = SmartBuddyTypography,
        shapes = SmartBuddyShapes,
        content = content
    )
}
