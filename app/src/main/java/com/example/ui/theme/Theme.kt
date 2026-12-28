package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CineLogColorScheme = darkColorScheme(
    primary = LogAmber,
    onPrimary = LogAmberDark,
    primaryContainer = LogAmberMuted,
    onPrimaryContainer = LogAmber,
    secondary = StudioGreen,
    onSecondary = StudioGreenDark,
    secondaryContainer = Color(0xFF132D1E),
    onSecondaryContainer = StudioGreen,
    tertiary = StreamBlue,
    onTertiary = TelemetryWhite,
    tertiaryContainer = StreamBlueDark,
    onTertiaryContainer = TelemetryWhite,
    background = ObsidianVoid,
    onBackground = TelemetryWhite,
    surface = SlateSurface,
    onSurface = TelemetryWhite,
    surfaceVariant = ElevatedControl,
    onSurfaceVariant = LabelGray,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = Color(0xFF111318),
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedControl,
    surfaceContainerHighest = PanelHighest,
    outline = Color(0xFF3E4452),
    outlineVariant = HairlineBorder,
    error = TallyRed,
    onError = TelemetryWhite,
    errorContainer = TallyRedMuted,
    onErrorContainer = TallyRedBright,
)

private val CineLogShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CineLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineLogColorScheme,
        typography = AppTypography,
        shapes = CineLogShapes,
        content = content,
    )
}
