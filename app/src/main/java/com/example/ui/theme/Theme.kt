package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val KorosiliFintechColorScheme = lightColorScheme(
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

val KoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun KoraBudgetTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = KorosiliFintechColorScheme,
        typography = AppTypography,
        shapes = KoraShapes,
        content = content
    )
}
