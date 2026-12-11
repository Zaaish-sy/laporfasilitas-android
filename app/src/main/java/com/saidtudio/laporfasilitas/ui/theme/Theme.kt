package com.saidtudio.laporfasilitas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Every role is set on purpose: a role left out would fall back to the template's purple-tinted
 * default and show up wherever a component uses it.
 */
private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandSurface,
    primaryContainer = BrandPrimaryLight,
    onPrimaryContainer = BrandPrimaryDark,
    inversePrimary = BrandPrimaryLight,
    secondary = BrandPrimaryDark,
    onSecondary = BrandSurface,
    secondaryContainer = BrandPrimaryLight,
    onSecondaryContainer = BrandPrimaryDark,
    tertiary = BrandAccent,
    onTertiary = BrandTextPrimary,
    tertiaryContainer = BrandAccentContainer,
    onTertiaryContainer = BrandTextPrimary,
    background = BrandBackground,
    onBackground = BrandTextPrimary,
    surface = BrandSurface,
    onSurface = BrandTextPrimary,
    surfaceVariant = BrandSurfaceContainer,
    onSurfaceVariant = BrandTextSecondary,
    surfaceTint = BrandPrimary,
    inverseSurface = BrandTextPrimary,
    inverseOnSurface = BrandSurface,
    error = BrandError,
    onError = BrandSurface,
    errorContainer = BrandErrorContainer,
    onErrorContainer = BrandOnErrorContainer,
    outline = BrandOutline,
    outlineVariant = BrandBorder,
    surfaceBright = BrandSurface,
    surfaceDim = BrandSurfaceContainerHighest,
    surfaceContainerLowest = BrandSurface,
    surfaceContainerLow = BrandBackground,
    surfaceContainer = BrandSurfaceContainer,
    surfaceContainerHigh = BrandBorder,
    surfaceContainerHighest = BrandSurfaceContainerHighest,
)

/**
 * The app has one look. It does not follow the system dark mode (the planning defines no dark
 * palette) and it does not use wallpaper colors, which would override the brand palette.
 */
@Composable
fun LaporFasilitasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
