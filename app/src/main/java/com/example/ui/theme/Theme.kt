package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

private val KinoDarkColorScheme = darkColorScheme(
    primary = KinoCoral,
    onPrimary = Color.White,
    primaryContainer = KinoCoralContainerDark,
    onPrimaryContainer = KinoCoralBright,
    secondary = KinoCyan,
    onSecondary = Color(0xFF002026),
    secondaryContainer = KinoCyanContainerDark,
    onSecondaryContainer = KinoCyan,
    tertiary = KinoAmber,
    onTertiary = Color(0xFF2B1A00),
    background = KinoObsidian,
    onBackground = KinoTextPrimaryDark,
    surface = KinoSurfaceDark,
    onSurface = KinoTextPrimaryDark,
    surfaceVariant = KinoSurfaceHighDark,
    onSurfaceVariant = KinoTextSecondaryDark,
    surfaceContainerLowest = KinoObsidian,
    surfaceContainerLow = KinoSurfaceDark,
    surfaceContainer = KinoSurfaceHighDark,
    surfaceContainerHigh = KinoSurfaceHighestDark,
    surfaceContainerHighest = Color(0xFF282D3F),
    outline = KinoBorderDark,
    outlineVariant = Color(0xFF1F2333),
    error = KinoErrorDark,
    onError = Color(0xFF2B0000),
)

private val KinoLightColorScheme = lightColorScheme(
    primary = KinoCoralDeep,
    onPrimary = Color.White,
    primaryContainer = KinoCoralContainerLight,
    onPrimaryContainer = KinoCoralDeep,
    secondary = KinoCyanDeep,
    onSecondary = Color.White,
    secondaryContainer = KinoCyanContainerLight,
    onSecondaryContainer = Color(0xFF004F5C),
    tertiary = Color(0xFFB36B00),
    onTertiary = Color.White,
    background = KinoPaper,
    onBackground = KinoTextPrimaryLight,
    surface = KinoSurfaceLight,
    onSurface = KinoTextPrimaryLight,
    surfaceVariant = KinoSurfaceHighLight,
    onSurfaceVariant = KinoTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = KinoPaper,
    surfaceContainer = KinoSurfaceHighLight,
    surfaceContainerHigh = KinoSurfaceHighestLight,
    surfaceContainerHighest = Color(0xFFDDE2EE),
    outline = KinoBorderLight,
    outlineVariant = Color(0xFFE7EBF3),
    error = KinoErrorLight,
    onError = Color.White,
)

@Composable
fun KinoTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) KinoDarkColorScheme else KinoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KinoTypography,
        shapes = KinoShapes,
        content = content,
    )
}
