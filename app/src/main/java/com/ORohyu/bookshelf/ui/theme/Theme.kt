package com.ORohyu.bookshelf.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MonochromeColorScheme = lightColorScheme(
    primary = MonoBlack,
    onPrimary = MonoWhite,
    primaryContainer = MonoLightGray,
    onPrimaryContainer = MonoDarkText,
    secondary = MonoDarkText,
    onSecondary = MonoWhite,
    secondaryContainer = MonoLightGray,
    onSecondaryContainer = MonoDarkText,
    tertiary = MonoSecondaryText,
    onTertiary = MonoWhite,
    tertiaryContainer = MonoLightGray,
    onTertiaryContainer = MonoDarkText,
    background = MonoBackground,
    onBackground = MonoDarkText,
    surface = MonoWhite,
    onSurface = MonoDarkText,
    surfaceVariant = MonoLightGray,
    onSurfaceVariant = MonoSecondaryText,
    surfaceTint = MonoWhite,
    surfaceBright = MonoWhite,
    surfaceDim = MonoBackground,
    surfaceContainerLowest = MonoWhite,
    surfaceContainerLow = MonoWhite,
    surfaceContainer = MonoWhite,
    surfaceContainerHigh = MonoWhite,
    surfaceContainerHighest = MonoBackground,
    outline = MonoOutline,
    outlineVariant = MonoBorder,
    error = MonoBlack,
    onError = MonoWhite,
    errorContainer = MonoLightGray,
    onErrorContainer = MonoDarkText,
    inverseSurface = MonoCharcoal,
    inverseOnSurface = MonoWhite,
    inversePrimary = MonoWhite,
    scrim = MonoBlack,
    primaryFixed = MonoLightGray,
    primaryFixedDim = MonoLightGray,
    onPrimaryFixed = MonoDarkText,
    onPrimaryFixedVariant = MonoSecondaryText,
    secondaryFixed = MonoLightGray,
    secondaryFixedDim = MonoLightGray,
    onSecondaryFixed = MonoDarkText,
    onSecondaryFixedVariant = MonoSecondaryText,
    tertiaryFixed = MonoLightGray,
    tertiaryFixedDim = MonoLightGray,
    onTertiaryFixed = MonoDarkText,
    onTertiaryFixedVariant = MonoSecondaryText
)

@Composable
fun BookShelfTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = Typography,
        content = content
    )
}
