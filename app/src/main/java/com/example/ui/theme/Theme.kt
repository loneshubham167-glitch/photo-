package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PhotoSelectDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = OnGoldDark,
    primaryContainer = DeepBronzeContainer,
    onPrimaryContainer = WarmGoldHighlight,
    secondary = EditingTeal,
    onSecondary = ObsidianBlack,
    secondaryContainer = EditingTealContainer,
    onSecondaryContainer = EditingTeal,
    tertiary = HeartRose,
    onTertiary = IvoryWhite,
    tertiaryContainer = HeartRoseContainer,
    onTertiaryContainer = HeartRose,
    background = ObsidianBlack,
    onBackground = IvoryWhite,
    surface = CharcoalSurface,
    onSurface = IvoryWhite,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = WarmSilver,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceVariant,
    surfaceContainerHigh = CharcoalElevated,
    outline = HairlineBorder,
    outlineVariant = GoldHairline,
    error = StatusError,
    onError = ObsidianBlack,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

val PhotoSelectShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PhotoSelectProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PhotoSelectDarkColorScheme,
        typography = PhotoSelectTypography,
        shapes = PhotoSelectShapes,
        content = content
    )
}
