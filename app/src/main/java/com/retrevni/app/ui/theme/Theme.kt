package com.retrevni.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.retrevni.app.R
import com.retrevni.app.storage.ThemeMode

@Immutable
data class StudioPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primaryButtonBg: Color,
    val primaryButtonFg: Color,
    val accentBlue: Color,
    val accentBluePressed: Color,
    val accentBlueText: Color,
    val danger: Color,
)

private val DarkStudioPalette = StudioPalette(
    isDark = true,
    background = Color(0xFF0A0A0C),
    surface = Color(0xFF141418),
    surfaceElevated = Color(0xFF1C1C22),
    border = Color(0xFF272730),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF8E8E98),
    primaryButtonBg = Color(0xFFFFFFFF),
    primaryButtonFg = Color(0xFF0A0A0C),
    accentBlue = Color(0xFF2563EB),
    accentBluePressed = Color(0xFF1D4ED8),
    accentBlueText = Color(0xFF60A5FA),
    danger = Color(0xFFEF4444),
)

private val LightStudioPalette = StudioPalette(
    isDark = false,
    background = Color(0xFFF6F7FA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEEF1F6),
    border = Color(0xFFE2E6EE),
    textPrimary = Color(0xFF0A0A0C),
    textSecondary = Color(0xFF64748B),
    primaryButtonBg = Color(0xFF000000),
    primaryButtonFg = Color(0xFFFFFFFF),
    accentBlue = Color(0xFF2563EB),
    accentBluePressed = Color(0xFF1D4ED8),
    accentBlueText = Color(0xFF2563EB),
    danger = Color(0xFFDC2626),
)

val LocalStudioColors = compositionLocalOf { DarkStudioPalette }

private val ThemeCrossfadeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Dynamic theme-aware studio color accessor so every screen automatically adapts
 * between Light Mode and Dark Mode with crisp contrast.
 */
object StudioColors {
    val Background: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.surface
    val SurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.surfaceElevated
    val Border: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.border
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.textSecondary
    val PrimaryButtonBg: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.primaryButtonBg
    val PrimaryButtonFg: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.primaryButtonFg
    val AccentBlueSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.accentBlueText
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalStudioColors.current.danger

    // Brand constants usable in non-composable contexts as well
    val AccentWhite: Color = Color(0xFFFFFFFF)
    val AccentBlue: Color = Color(0xFF2563EB)
    val AccentBluePressed: Color = Color(0xFF1D4ED8)
}

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

val RetrevniTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.1.sp
    ),
)

private val DarkStudioColorScheme = darkColorScheme(
    primary = DarkStudioPalette.accentBlue,
    onPrimary = Color.White,
    secondary = DarkStudioPalette.accentBlueText,
    onSecondary = DarkStudioPalette.background,
    background = DarkStudioPalette.background,
    onBackground = DarkStudioPalette.textPrimary,
    surface = DarkStudioPalette.surface,
    onSurface = DarkStudioPalette.textPrimary,
    surfaceVariant = DarkStudioPalette.surfaceElevated,
    onSurfaceVariant = DarkStudioPalette.textSecondary,
    outline = DarkStudioPalette.border,
    error = DarkStudioPalette.danger,
    onError = Color.White,
)

private val LightStudioColorScheme = lightColorScheme(
    primary = LightStudioPalette.accentBlue,
    onPrimary = Color.White,
    secondary = LightStudioPalette.accentBlueText,
    onSecondary = Color.White,
    background = LightStudioPalette.background,
    onBackground = LightStudioPalette.textPrimary,
    surface = LightStudioPalette.surface,
    onSurface = LightStudioPalette.textPrimary,
    surfaceVariant = LightStudioPalette.surfaceElevated,
    onSurfaceVariant = LightStudioPalette.textSecondary,
    outline = LightStudioPalette.border,
    error = LightStudioPalette.danger,
    onError = Color.White,
)

@Composable
fun RetrevniTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val target = if (isDark) DarkStudioPalette else LightStudioPalette
    val animSpec = tween<Color>(durationMillis = 320, easing = ThemeCrossfadeEase)

    val background by animateColorAsState(target.background, animSpec, label = "theme_bg")
    val surface by animateColorAsState(target.surface, animSpec, label = "theme_surface")
    val surfaceElevated by animateColorAsState(target.surfaceElevated, animSpec, label = "theme_surface_elevated")
    val border by animateColorAsState(target.border, animSpec, label = "theme_border")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "theme_text_primary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "theme_text_secondary")
    val primaryButtonBg by animateColorAsState(target.primaryButtonBg, animSpec, label = "theme_primary_btn_bg")
    val primaryButtonFg by animateColorAsState(target.primaryButtonFg, animSpec, label = "theme_primary_btn_fg")
    val accentBlueText by animateColorAsState(target.accentBlueText, animSpec, label = "theme_accent_text")
    val danger by animateColorAsState(target.danger, animSpec, label = "theme_danger")

    val animatedPalette = StudioPalette(
        isDark = isDark,
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        border = border,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        primaryButtonBg = primaryButtonBg,
        primaryButtonFg = primaryButtonFg,
        accentBlue = target.accentBlue,
        accentBluePressed = target.accentBluePressed,
        accentBlueText = accentBlueText,
        danger = danger,
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = animatedPalette.accentBlue,
            onPrimary = Color.White,
            secondary = animatedPalette.accentBlueText,
            onSecondary = animatedPalette.background,
            background = animatedPalette.background,
            onBackground = animatedPalette.textPrimary,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            surfaceVariant = animatedPalette.surfaceElevated,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.border,
            error = animatedPalette.danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = animatedPalette.accentBlue,
            onPrimary = Color.White,
            secondary = animatedPalette.accentBlueText,
            onSecondary = Color.White,
            background = animatedPalette.background,
            onBackground = animatedPalette.textPrimary,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            surfaceVariant = animatedPalette.surfaceElevated,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.border,
            error = animatedPalette.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(LocalStudioColors provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RetrevniTypography
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides RetrevniTypography.bodyLarge
            ) {
                content()
            }
        }
    }
}
