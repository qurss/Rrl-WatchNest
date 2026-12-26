package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class WatchNestThemePreset(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val inputFill: Color,
    val border: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color
)

data class WatchNestAccentPreset(
    val id: String,
    val label: String,
    val primary: Color,
    val onPrimary: Color
)

data class AvatarStylePreset(
    val id: String,
    val start: Color,
    val end: Color
)

object WatchNestCatalog {
    val themes = listOf(
        WatchNestThemePreset(
            id = "cinema",
            label = "Gece Sineması",
            isDark = true,
            background = Color(0xFF0B0E14),
            surface = Color(0xFF131823),
            surfaceElevated = Color(0xFF1B2231),
            inputFill = Color(0xFF1E2636),
            border = Color(0xFF283246),
            onBackground = Color(0xFFF3F6FC),
            onSurfaceMuted = Color(0xFF93A0B8)
        ),
        WatchNestThemePreset(
            id = "studio",
            label = "Gündüz Stüdyo",
            isDark = false,
            background = Color(0xFFF3F6FA),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFEAF0F6),
            inputFill = Color(0xFFE8EEF5),
            border = Color(0xFFD2DCE8),
            onBackground = Color(0xFF0E1726),
            onSurfaceMuted = Color(0xFF53657D)
        ),
        WatchNestThemePreset(
            id = "ocean",
            label = "Derin Okyanus",
            isDark = true,
            background = Color(0xFF071521),
            surface = Color(0xFF0E2133),
            surfaceElevated = Color(0xFF153048),
            inputFill = Color(0xFF17344E),
            border = Color(0xFF214666),
            onBackground = Color(0xFFEEF7FF),
            onSurfaceMuted = Color(0xFF8FB0CC)
        ),
        WatchNestThemePreset(
            id = "evening",
            label = "Sıcak Akşam",
            isDark = true,
            background = Color(0xFF1A1016),
            surface = Color(0xFF261820),
            surfaceElevated = Color(0xFF33212B),
            inputFill = Color(0xFF382430),
            border = Color(0xFF4B3140),
            onBackground = Color(0xFFFFF2F7),
            onSurfaceMuted = Color(0xFFC29DB0)
        ),
        WatchNestThemePreset(
            id = "forest",
            label = "Kuzey Ormanı",
            isDark = true,
            background = Color(0xFF0B1A16),
            surface = Color(0xFF122620),
            surfaceElevated = Color(0xFF1A332B),
            inputFill = Color(0xFF1D362E),
            border = Color(0xFF26473C),
            onBackground = Color(0xFFF1F8F5),
            onSurfaceMuted = Color(0xFF93ADA2)
        )
    )

    val accents = listOf(
        WatchNestAccentPreset("coral", "Mercan", Color(0xFFFF5D6C), Color(0xFF1B0609)),
        WatchNestAccentPreset("amber", "Kehribar", Color(0xFFF5A623), Color(0xFF231600)),
        WatchNestAccentPreset("emerald", "Zümrüt", Color(0xFF12B886), Color(0xFF022117)),
        WatchNestAccentPreset("sky", "Gökyüzü", Color(0xFF16A3F7), Color(0xFF031926)),
        WatchNestAccentPreset("berry", "Böğürtlen", Color(0xFFE64980), Color(0xFF260311))
    )

    val avatarStyles = listOf(
        AvatarStylePreset("peach", Color(0xFFEB9062), Color(0xFFBB6152)),
        AvatarStylePreset("cobalt", Color(0xFF1E96FC), Color(0xFF1766D6)),
        AvatarStylePreset("pine", Color(0xFF139A68), Color(0xFF0D7150)),
        AvatarStylePreset("sunset", Color(0xFFFF3A7C), Color(0xFFFF7A2F)),
        AvatarStylePreset("slate", Color(0xFF344257), Color(0xFF202A38)),
        AvatarStylePreset("bronze", Color(0xFFD68808), Color(0xFF9B5A00))
    )

    fun themeById(id: String): WatchNestThemePreset =
        themes.firstOrNull { it.id == id } ?: themes.last() // forest default

    fun accentById(id: String): WatchNestAccentPreset =
        accents.firstOrNull { it.id == id } ?: accents[3] // sky default

    fun avatarById(id: String): AvatarStylePreset =
        avatarStyles.firstOrNull { it.id == id } ?: avatarStyles[3] // sunset default
}
