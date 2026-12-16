package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalPlazaPalette = staticCompositionLocalOf {
    paletteFor(PlazaThemeOption.CLASSIC_CLEAN)
}

@Composable
fun ErrowPlazaTheme(
    themeOption: PlazaThemeOption = PlazaThemeOption.CLASSIC_CLEAN,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeOption)
    val colorScheme = if (themeOption.isDark) {
        darkColorScheme(
            primary = palette.primaryBlue,
            onPrimary = palette.onPrimary,
            background = palette.bgColor,
            onBackground = palette.onBackground,
            surface = palette.surfaceCard,
            onSurface = palette.onBackground,
            surfaceVariant = palette.pillSurface,
            onSurfaceVariant = palette.onSurfaceMuted,
            outline = palette.pillBorder,
            error = palette.arrowError
        )
    } else {
        lightColorScheme(
            primary = palette.primaryBlue,
            onPrimary = palette.onPrimary,
            background = palette.bgColor,
            onBackground = palette.onBackground,
            surface = palette.surfaceCard,
            onSurface = palette.onBackground,
            surfaceVariant = palette.pillSurface,
            onSurfaceVariant = palette.onSurfaceMuted,
            outline = palette.pillBorder,
            error = palette.arrowError
        )
    }

    CompositionLocalProvider(LocalPlazaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
