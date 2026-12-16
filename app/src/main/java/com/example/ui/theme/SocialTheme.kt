package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val SocialLightColorScheme = lightColorScheme(
    primary = CoralRed,
    onPrimary = Color.White,
    primaryContainer = SoftPink,
    onPrimaryContainer = Color(0xFF9E1F2A),
    secondary = PeachAccent,
    onSecondary = DarkCharcoal,
    secondaryContainer = SoftPeachSurface,
    onSecondaryContainer = DarkCharcoal,
    tertiary = SunshineYellow,
    onTertiary = DarkCharcoal,
    tertiaryContainer = SoftYellowSurface,
    onTertiaryContainer = DarkCharcoal,
    background = WarmWhiteBg,
    onBackground = DarkCharcoal,
    surface = PureWhiteCard,
    onSurface = DarkCharcoal,
    surfaceVariant = SoftCreamBg,
    onSurfaceVariant = SoftGray,
    outline = WarmBorder,
    outlineVariant = WarmBorderSubtle,
    error = Color(0xFFD92D42),
    onError = Color.White
)

private val SocialExtendedColors = SmartStudyExtendedColors(
    isDark = false,
    coralAccent = CoralRed,
    peachAccent = PeachAccent,
    pinkAccent = VibrantPink,
    softPink = SoftPink,
    yellowAccent = SunshineYellow,
    orangeAccent = EnergeticOrange,
    goldAccent = WarmAmberText,
    lavenderHighlight = VibrantPink,
    mintProgress = FreshMint,
    heroGradient = Brush.linearGradient(
        listOf(CoralRed, PeachAccent, SunshineYellow)
    ),
    softHeroGradient = Brush.linearGradient(
        listOf(SoftCreamBg, SoftPink.copy(alpha = 0.85f), SoftYellowSurface.copy(alpha = 0.8f))
    ),
    primaryButtonGradient = Brush.horizontalGradient(
        listOf(CoralRed, VibrantPink)
    ),
    storyRingGradient = Brush.sweepGradient(
        listOf(CoralRed, PeachAccent, SunshineYellow, VibrantPink, CoralRed)
    ),
    canvasTop = WarmWhiteBg,
    canvasBottom = SoftCreamBg,
    cardElevated = PureWhiteCard
)

/**
 * Youthful, bright, warm-light Social Experience theme using Warm White (#FFFDF9),
 * Soft Cream (#FFF6EC), Coral Red (#FF5C62), Peach (#FFB58A), Yellow (#FFD95A), and Soft Pink (#FFE0E8).
 */
@Composable
fun SocialTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(LocalSmartStudyColors provides SocialExtendedColors) {
        MaterialTheme(
            colorScheme = SocialLightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
