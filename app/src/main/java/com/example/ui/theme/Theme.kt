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
import com.example.domain.model.ThemeMode

private val RenalinkDarkColorScheme = darkColorScheme(
    primary = CyanAccentDark,
    onPrimary = Color(0xFF001F26),
    primaryContainer = CyanMutedDark,
    onPrimaryContainer = Color(0xFFB5F5FF),
    secondary = IndigoAccentDark,
    onSecondary = Color(0xFF0C1E38),
    secondaryContainer = Color(0xFF1D2D47),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = StatusSuccessDark,
    onTertiary = Color(0xFF022C22),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E293B),
    error = StatusErrorDark,
    onError = Color(0xFF3F0A0A)
)

private val RenalinkLightColorScheme = lightColorScheme(
    primary = CyanAccentLight,
    onPrimary = Color.White,
    primaryContainer = CyanMutedLight,
    onPrimaryContainer = Color(0xFF002930),
    secondary = IndigoAccentLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E8F5),
    onSecondaryContainer = Color(0xFF102542),
    tertiary = StatusSuccessLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = StatusErrorLight,
    onError = Color.White
)

val RenalinkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun RenalinkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) RenalinkDarkColorScheme else RenalinkLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RenalinkTypography,
        shapes = RenalinkShapes,
        content = content
    )
}
