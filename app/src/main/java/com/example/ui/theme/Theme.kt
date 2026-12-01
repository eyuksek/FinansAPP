package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeModeOption

@Immutable
data class VaultExtendedColors(
    val surfaceContainerLowest: Color = VaultSurfaceContainerLowest,
    val surfaceContainerLow: Color = VaultSurfaceContainerLow,
    val surfaceContainer: Color = VaultSurfaceContainer,
    val surfaceContainerHigh: Color = VaultSurfaceContainerHigh,
    val surfaceContainerHighest: Color = VaultSurfaceContainerHighest,
    val surfaceBright: Color = VaultSurfaceBright,
    val secondaryFixed: Color = VaultSecondaryFixed,
    val primaryFixed: Color = VaultPrimaryFixed
)

private val VaultDarkExtendedColors = VaultExtendedColors(
    surfaceContainerLowest = VaultSurfaceContainerLowest,
    surfaceContainerLow = VaultSurfaceContainerLow,
    surfaceContainer = VaultSurfaceContainer,
    surfaceContainerHigh = VaultSurfaceContainerHigh,
    surfaceContainerHighest = VaultSurfaceContainerHighest,
    surfaceBright = VaultSurfaceBright,
    secondaryFixed = VaultSecondaryFixed,
    primaryFixed = VaultPrimaryFixed
)

private val VaultLightExtendedColors = VaultExtendedColors(
    surfaceContainerLowest = VaultLightSurfaceContainerLowest,
    surfaceContainerLow = VaultLightSurfaceContainerLow,
    surfaceContainer = VaultLightSurfaceContainer,
    surfaceContainerHigh = VaultLightSurfaceContainerHigh,
    surfaceContainerHighest = VaultLightSurfaceContainerHighest,
    surfaceBright = VaultLightSurfaceBright,
    secondaryFixed = VaultLightSecondaryFixed,
    primaryFixed = VaultLightPrimaryFixed
)

val LocalVaultColors = staticCompositionLocalOf { VaultDarkExtendedColors }

private val OneVaultDarkColorScheme = darkColorScheme(
    primary = VaultPrimary,
    onPrimary = VaultOnPrimary,
    primaryContainer = VaultPrimaryContainer,
    onPrimaryContainer = VaultOnPrimaryContainer,
    inversePrimary = VaultInversePrimary,
    secondary = VaultSecondary,
    onSecondary = VaultOnSecondary,
    secondaryContainer = VaultSecondaryContainer,
    onSecondaryContainer = VaultOnSecondaryContainer,
    tertiary = VaultTertiary,
    onTertiary = VaultOnTertiary,
    tertiaryContainer = VaultTertiaryContainer,
    onTertiaryContainer = VaultOnTertiaryContainer,
    background = VaultBackground,
    onBackground = VaultOnBackground,
    surface = VaultSurface,
    onSurface = VaultOnSurface,
    surfaceVariant = VaultSurfaceVariant,
    onSurfaceVariant = VaultOnSurfaceVariant,
    surfaceTint = VaultPrimary,
    inverseSurface = VaultInverseSurface,
    inverseOnSurface = VaultInverseOnSurface,
    error = VaultError,
    onError = VaultOnError,
    errorContainer = VaultErrorContainer,
    onErrorContainer = VaultOnErrorContainer,
    outline = VaultOutline,
    outlineVariant = VaultOutlineVariant,
    surfaceContainerLowest = VaultSurfaceContainerLowest,
    surfaceContainerLow = VaultSurfaceContainerLow,
    surfaceContainer = VaultSurfaceContainer,
    surfaceContainerHigh = VaultSurfaceContainerHigh,
    surfaceContainerHighest = VaultSurfaceContainerHighest
)

private val OneVaultLightColorScheme = lightColorScheme(
    primary = VaultLightPrimary,
    onPrimary = VaultLightOnPrimary,
    primaryContainer = VaultLightPrimaryContainer,
    onPrimaryContainer = VaultLightOnPrimaryContainer,
    inversePrimary = VaultLightInversePrimary,
    secondary = VaultLightSecondary,
    onSecondary = VaultLightOnSecondary,
    secondaryContainer = VaultLightSecondaryContainer,
    onSecondaryContainer = VaultLightOnSecondaryContainer,
    tertiary = VaultLightTertiary,
    onTertiary = VaultLightOnTertiary,
    tertiaryContainer = VaultLightTertiaryContainer,
    onTertiaryContainer = VaultLightOnTertiaryContainer,
    background = VaultLightBackground,
    onBackground = VaultLightOnBackground,
    surface = VaultLightSurface,
    onSurface = VaultLightOnSurface,
    surfaceVariant = VaultLightSurfaceVariant,
    onSurfaceVariant = VaultLightOnSurfaceVariant,
    surfaceTint = VaultLightPrimary,
    inverseSurface = VaultLightInverseSurface,
    inverseOnSurface = VaultLightInverseOnSurface,
    error = VaultLightError,
    onError = VaultLightOnError,
    errorContainer = VaultLightErrorContainer,
    onErrorContainer = VaultLightOnErrorContainer,
    outline = VaultLightOutline,
    outlineVariant = VaultLightOutlineVariant,
    surfaceContainerLowest = VaultLightSurfaceContainerLowest,
    surfaceContainerLow = VaultLightSurfaceContainerLow,
    surfaceContainer = VaultLightSurfaceContainer,
    surfaceContainerHigh = VaultLightSurfaceContainerHigh,
    surfaceContainerHighest = VaultLightSurfaceContainerHighest
)

val OneVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun OneVaultTheme(
    themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
    }

    val colorScheme = if (darkTheme) OneVaultDarkColorScheme else OneVaultLightColorScheme
    val extendedColors = if (darkTheme) VaultDarkExtendedColors else VaultLightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalVaultColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OneVaultTypography,
            shapes = OneVaultShapes,
            content = content
        )
    }
}
