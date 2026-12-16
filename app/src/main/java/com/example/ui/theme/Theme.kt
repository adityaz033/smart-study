package com.example.ui.theme

import android.app.Activity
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SmartStudyLightColorScheme = lightColorScheme(
    primary = CoralRed,
    onPrimary = Color.White,
    primaryContainer = SoftPink,
    onPrimaryContainer = Color(0xFF9E1F2A),
    secondary = EnergeticOrange,
    onSecondary = Color.White,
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

private val SmartStudyDarkColorScheme = darkColorScheme(
    primary = CoralRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF562328),
    onPrimaryContainer = SoftPink,
    secondary = PeachAccent,
    onSecondary = DarkCharcoal,
    secondaryContainer = Color(0xFF4E3325),
    onSecondaryContainer = SoftPeachSurface,
    tertiary = SunshineYellow,
    onTertiary = DarkCharcoal,
    tertiaryContainer = Color(0xFF4A3D17),
    onTertiaryContainer = SoftYellowSurface,
    background = WarmCharcoalBg,
    onBackground = TextPrimaryDark,
    surface = WarmCharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = WarmCharcoalSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = WarmCharcoalBorder,
    outlineVariant = Color(0xFF3A2F2B),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF33080D)
)

@Immutable
data class SmartStudyExtendedColors(
    val isDark: Boolean,
    val coralAccent: Color,
    val peachAccent: Color,
    val pinkAccent: Color,
    val softPink: Color,
    val yellowAccent: Color,
    val orangeAccent: Color,
    val goldAccent: Color,
    val lavenderHighlight: Color,
    val mintProgress: Color,
    val heroGradient: Brush,
    val softHeroGradient: Brush,
    val primaryButtonGradient: Brush,
    val storyRingGradient: Brush,
    val canvasTop: Color,
    val canvasBottom: Color,
    val cardElevated: Color
)

private val LightExtendedColors = SmartStudyExtendedColors(
    isDark = false,
    coralAccent = CoralRed,
    peachAccent = PeachAccent,
    pinkAccent = VibrantPink,
    softPink = SoftPink,
    yellowAccent = SunshineYellow,
    orangeAccent = EnergeticOrange,
    goldAccent = WarmAmberText,
    lavenderHighlight = EnergeticOrange,
    mintProgress = FreshMint,
    heroGradient = Brush.linearGradient(
        listOf(CoralRed, EnergeticOrange, PeachAccent)
    ),
    softHeroGradient = Brush.linearGradient(
        listOf(SoftCreamBg, SoftPink.copy(alpha = 0.72f), SoftYellowSurface.copy(alpha = 0.78f))
    ),
    primaryButtonGradient = Brush.horizontalGradient(
        listOf(CoralRed, EnergeticOrange)
    ),
    storyRingGradient = Brush.sweepGradient(
        listOf(CoralRed, EnergeticOrange, SunshineYellow, VibrantPink, CoralRed)
    ),
    canvasTop = WarmWhiteBg,
    canvasBottom = SoftCreamBg,
    cardElevated = SoftCreamBg
)

private val DarkExtendedColors = SmartStudyExtendedColors(
    isDark = true,
    coralAccent = CoralRed,
    peachAccent = PeachAccent,
    pinkAccent = VibrantPink,
    softPink = Color(0xFF4B2834),
    yellowAccent = SunshineYellow,
    orangeAccent = EnergeticOrange,
    goldAccent = SunshineYellow,
    lavenderHighlight = PeachAccent,
    mintProgress = FreshMint,
    heroGradient = Brush.linearGradient(
        listOf(CoralRedDeep, EnergeticOrange, Color(0xFF8C4630))
    ),
    softHeroGradient = Brush.linearGradient(
        listOf(WarmCharcoalSurfaceElevated, Color(0xFF402B2B))
    ),
    primaryButtonGradient = Brush.horizontalGradient(
        listOf(CoralRed, EnergeticOrange)
    ),
    storyRingGradient = Brush.sweepGradient(
        listOf(CoralRed, EnergeticOrange, SunshineYellow, VibrantPink, CoralRed)
    ),
    canvasTop = WarmCharcoalBg,
    canvasBottom = WarmCharcoalBgBottom,
    cardElevated = WarmCharcoalSurfaceElevated
)

val LocalSmartStudyColors = staticCompositionLocalOf { LightExtendedColors }

object SmartSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object SmartRadius {
    val sm: Dp = 12.dp
    val md: Dp = 18.dp
    val lg: Dp = 24.dp
    val xl: Dp = 28.dp
    val pill: Dp = 999.dp
}

val AppShapes = Shapes(
    small = RoundedCornerShape(SmartRadius.sm),
    medium = RoundedCornerShape(SmartRadius.md),
    large = RoundedCornerShape(SmartRadius.lg),
    extraLarge = RoundedCornerShape(SmartRadius.xl)
)

@Composable
fun SmartStudyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SmartStudyDarkColorScheme else SmartStudyLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSmartStudyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
