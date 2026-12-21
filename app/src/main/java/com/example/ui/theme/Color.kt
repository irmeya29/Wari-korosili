package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Korosili Institutional Fintech Palette: Dark Burnt Orange, Pure White, Pitch Black (ZERO Gradients)
val FintechCanvasLight = Color(0xFFF5F5F7)
val PureWhiteSurface = Color(0xFFFFFFFF)
val SoftNeutralSurface = Color(0xFFEEEEF1)
val SubtleNeutralSurface = Color(0xFFE4E4E8)
val HairlineBorder = Color(0xFFDDDDE2)
val StrongBorder = Color(0xFFC5C5CD)

val PitchBlack = Color(0xFF0A0A0A)
val DarkCardSurface = Color(0xFF141417)
val CharcoalSurface = Color(0xFF1A1A1E)
val CharcoalElevated = Color(0xFF222227)
val CharcoalBorder = Color(0xFF2B2B30)
val MutedInk = Color(0xFF5A5A63)
val OnDarkMuted = Color(0xFFA3A3AD)

val DarkOrangePrimary = Color(0xFFD94E0F)
val DarkOrangePressed = Color(0xFFB53D08)
val DarkOrangeTint = Color(0xFFFCEBE3)
val DarkOrangeTintDark = Color(0xFF2E170C)
val DarkOrangeOnTint = Color(0xFF7D2703)
val DarkOrangeOnTintDark = Color(0xFFFFB28E)

// Semantic financial accents calibrated for Orange/Black/White Swiss Fintech clarity
val EmeraldPrimary = Color(0xFF0E7C5B) // Crisp institutional positive/income accent
val ChampagneAmber = Color(0xFFB45309) // Deep amber warning (80-100% cap)
val CoralError = Color(0xFFC81E1E)     // High-contrast expense/over-budget red
val SkyTransfer = Color(0xFF1D4ED8)    // Clean institutional transfer cobalt

// Keep legacy color token aliases clean where referenced across components
val ObsidianBackground = PitchBlack
val SlateSurface = PureWhiteSurface
val SlateSurfaceElevated = CharcoalSurface
val EmeraldContainer = PitchBlack

// Curated flat solid colors for categories, tags, and accounts
val CategoryColorHexes = listOf(
    "#D94E0F",
    "#0A0A0A",
    "#0E7C5B",
    "#1D4ED8",
    "#B45309",
    "#C81E1E",
    "#4F46E5",
    "#0F766E",
    "#6D28D9",
    "#52525B"
)

fun parseHexColor(hex: String, fallback: Color = DarkOrangePrimary): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val colorInt = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000 or colorInt)
            8 -> Color(colorInt)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
