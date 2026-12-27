package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LuxoraDarkColorScheme = darkColorScheme(
    primary = LuxoraCyan,
    onPrimary = LuxoraObsidian,
    primaryContainer = LuxoraElectricBlue.copy(alpha = 0.25f),
    onPrimaryContainer = LuxoraCyanSoft,
    secondary = LuxoraViolet,
    onSecondary = LuxoraWhite,
    secondaryContainer = LuxoraViolet.copy(alpha = 0.22f),
    onSecondaryContainer = LuxoraWhite,
    tertiary = LuxoraElectricBlue,
    onTertiary = LuxoraWhite,
    background = LuxoraObsidian,
    onBackground = LuxoraWhite,
    surface = LuxoraDeepNavy,
    onSurface = LuxoraWhite,
    surfaceVariant = LuxoraMidnight,
    onSurfaceVariant = LuxoraTextSecondary,
    surfaceContainerLowest = LuxoraObsidian,
    surfaceContainerLow = LuxoraDeepNavy,
    surfaceContainer = LuxoraMidnight,
    surfaceContainerHigh = LuxoraSurfaceHigh,
    outline = GlassBorderSubtle,
    outlineVariant = GlassBorderGlow,
    error = StatusError,
    onError = LuxoraObsidian,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

val LuxoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LuxoraNexusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LuxoraDarkColorScheme,
        typography = LuxoraTypography,
        shapes = LuxoraShapes,
        content = content
    )
}
