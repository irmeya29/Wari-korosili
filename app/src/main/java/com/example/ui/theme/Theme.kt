package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val KorosiliLightColorScheme = lightColorScheme(
    primary = DarkOrangePrimary,
    onPrimary = PureWhiteSurface,
    primaryContainer = DarkOrangeTint,
    onPrimaryContainer = DarkOrangeOnTint,
    secondary = PitchBlack,
    onSecondary = PureWhiteSurface,
    secondaryContainer = SoftNeutralSurface,
    onSecondaryContainer = PitchBlack,
    tertiary = ChampagneAmber,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = CoralError,
    onError = PureWhiteSurface,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = FintechCanvasLight,
    onBackground = PitchBlack,
    surface = PureWhiteSurface,
    onSurface = PitchBlack,
    surfaceVariant = SoftNeutralSurface,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = FintechCanvasLight,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerHigh = SoftNeutralSurface,
    surfaceContainerHighest = SubtleNeutralSurface,
    outline = StrongBorder,
    outlineVariant = HairlineBorder
)

private val KorosiliDarkColorScheme = darkColorScheme(
    primary = DarkOrangePrimary,
    onPrimary = PureWhiteSurface,
    primaryContainer = DarkOrangeTintDark,
    onPrimaryContainer = DarkOrangeOnTintDark,
    secondary = PureWhiteSurface,
    onSecondary = PitchBlack,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = PureWhiteSurface,
    tertiary = ChampagneAmber,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = Color(0xFF33230C),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = Color(0xFFEF4444),
    onError = PureWhiteSurface,
    errorContainer = Color(0xFF3B1212),
    onErrorContainer = Color(0xFFFCA5A5),
    background = PitchBlack,
    onBackground = PureWhiteSurface,
    surface = DarkCardSurface,
    onSurface = PureWhiteSurface,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = OnDarkMuted,
    surfaceContainerLowest = PitchBlack,
    surfaceContainerLow = DarkCardSurface,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalBorder,
    outline = Color(0xFF45454F),
    outlineVariant = CharcoalBorder
)

val KoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun KoraBudgetTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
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

    MaterialTheme(
        colorScheme = if (darkTheme) KorosiliDarkColorScheme else KorosiliLightColorScheme,
        typography = AppTypography,
        shapes = KoraShapes,
        content = content
    )
}
