package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AcousticColors(
    val chartWell: Color,
    val chartGrid: Color,
    val targetBand: Color,
    val pitchTrace: Color,
    val resonanceTrace: Color,
    val droneAccent: Color,
    val recordingActive: Color,
    val onRecordingActive: Color,
    val inTarget: Color,
    val navHaloRim: Color,
    val navHaloGlow: Color
)

private val LightAcousticColors = AcousticColors(
    chartWell = LightChartWell,
    chartGrid = LightChartGrid,
    targetBand = LightTargetBand,
    pitchTrace = LightPitchTrace,
    resonanceTrace = LightResonanceTrace,
    droneAccent = LightDroneGuide,
    recordingActive = LightRecordingRed,
    onRecordingActive = OnRecordingRed,
    inTarget = LightInTargetGreen,
    navHaloRim = LightNavHaloRim,
    navHaloGlow = LightNavHaloGlow
)

val LocalAcousticColors = staticCompositionLocalOf { LightAcousticColors }

private val ResonaLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val ResonaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ResonaTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAcousticColors provides LightAcousticColors) {
        MaterialTheme(
            colorScheme = ResonaLightColorScheme,
            typography = ResonaTypography,
            shapes = ResonaShapes,
            content = content
        )
    }
}
