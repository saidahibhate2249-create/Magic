package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MagicBrewLuxuryColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = EspressoDarkest,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldBright,
    secondary = CaramelAccent,
    onSecondary = EspressoDarkest,
    secondaryContainer = CaramelContainer,
    onSecondaryContainer = CreamText,
    tertiary = MintSuccess,
    onTertiary = EspressoDarkest,
    tertiaryContainer = MintSuccessContainer,
    onTertiaryContainer = MintSuccess,
    background = EspressoDarkest,
    onBackground = CreamText,
    surface = ChocolateRoast,
    onSurface = CreamText,
    surfaceVariant = CocoaSurface,
    onSurfaceVariant = LatteSecondaryText,
    surfaceContainerLow = ChocolateRoast,
    surfaceContainer = CocoaSurface,
    surfaceContainerHigh = MochaElevated,
    outline = MochaBorder,
    outlineVariant = MochaElevated,
    error = RoseError,
    onError = EspressoDarkest,
    errorContainer = RoseErrorContainer,
    onErrorContainer = CreamText
)

val MagicBrewShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MagicBrewTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MagicBrewLuxuryColorScheme,
        typography = Typography,
        shapes = MagicBrewShapes,
        content = content
    )
}
