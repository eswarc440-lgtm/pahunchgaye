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

private val PahunchLightColorScheme = lightColorScheme(
    primary = NavyInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = NavyDeep,
    secondary = AmberBeacon,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberOnContainerLight,
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SafeContainerLight,
    onTertiaryContainer = SafeOnContainerLight,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertContainerLight,
    onErrorContainer = AlertOnContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
)

private val PahunchDarkColorScheme = darkColorScheme(
    primary = AmberBright,
    onPrimary = Color(0xFF1E1300),
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = Color(0xFF93C5FD),
    onSecondary = NavyDeep,
    secondaryContainer = NavyMid,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = SafeEmeraldBright,
    onTertiary = Color(0xFF002114),
    tertiaryContainer = SafeContainerDark,
    onTertiaryContainer = SafeOnContainerDark,
    error = AlertCrimsonBright,
    onError = Color(0xFF3F0A0A),
    errorContainer = AlertContainerDark,
    onErrorContainer = AlertOnContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
)

val PahunchShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PahunchGayeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PahunchDarkColorScheme else PahunchLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PahunchTypography,
        shapes = PahunchShapes,
        content = content,
    )
}
