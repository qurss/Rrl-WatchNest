package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.LocalWatchNestLowSpec

@Immutable
data class WatchNestColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val inputFill: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val isDark: Boolean,
    val danger: Color = Color(0xFFFF5D6C),
    val success: Color = Color(0xFF12B886),
    val warning: Color = Color(0xFFF5A623)
)

val LocalWatchNestColors = staticCompositionLocalOf {
    val preset = WatchNestCatalog.themeById("forest")
    val accent = WatchNestCatalog.accentById("sky")
    WatchNestColors(
        background = preset.background,
        surface = preset.surface,
        surfaceElevated = preset.surfaceElevated,
        inputFill = preset.inputFill,
        border = preset.border,
        textPrimary = preset.onBackground,
        textMuted = preset.onSurfaceMuted,
        accent = accent.primary,
        onAccent = Color.White,
        isDark = preset.isDark
    )
}

private val WatchNestShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WatchNestTheme(
    themeId: String = "forest",
    accentId: String = "sky",
    lowSpecMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val preset = WatchNestCatalog.themeById(themeId)
    val accent = WatchNestCatalog.accentById(accentId)
    val onAccentColor = if (accent.id == "amber") Color(0xFF1E1400) else Color.White

    val customColors = WatchNestColors(
        background = preset.background,
        surface = preset.surface,
        surfaceElevated = preset.surfaceElevated,
        inputFill = preset.inputFill,
        border = preset.border,
        textPrimary = preset.onBackground,
        textMuted = preset.onSurfaceMuted,
        accent = accent.primary,
        onAccent = onAccentColor,
        isDark = preset.isDark
    )

    val colorScheme = if (preset.isDark) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = onAccentColor,
            secondary = accent.primary,
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated,
            onSurfaceVariant = preset.onSurfaceMuted,
            outline = preset.border,
            error = Color(0xFFFF5D6C)
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = onAccentColor,
            secondary = accent.primary,
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated,
            onSurfaceVariant = preset.onSurfaceMuted,
            outline = preset.border,
            error = Color(0xFFD93848)
        )
    }

    CompositionLocalProvider(
        LocalWatchNestColors provides customColors,
        LocalWatchNestLowSpec provides lowSpecMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WatchNestTypography,
            shapes = WatchNestShapes,
            content = content
        )
    }
}
