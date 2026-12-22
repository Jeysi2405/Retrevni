package com.retrevni.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.retrevni.app.R

object StudioColors {
    val Background = Color(0xFF0A0A0C)
    val Surface = Color(0xFF141418)
    val SurfaceElevated = Color(0xFF1C1C22)
    val Border = Color(0xFF272730)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF8E8E98)
    val AccentWhite = Color(0xFFFFFFFF)
    val AccentBlue = Color(0xFF2563EB)
    val AccentBluePressed = Color(0xFF1D4ED8)
    val AccentBlueSoft = Color(0xFF60A5FA)
    val Danger = Color(0xFFEF4444)
}

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

private val DefaultTypography = Typography()

val RetrevniTypography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(fontFamily = DmSansFontFamily),
    displayMedium = DefaultTypography.displayMedium.copy(fontFamily = DmSansFontFamily),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = DmSansFontFamily),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = DmSansFontFamily),
    headlineMedium = DefaultTypography.headlineMedium.copy(fontFamily = DmSansFontFamily),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = DmSansFontFamily),
    titleLarge = DefaultTypography.titleLarge.copy(fontFamily = DmSansFontFamily),
    titleMedium = DefaultTypography.titleMedium.copy(fontFamily = DmSansFontFamily),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = DmSansFontFamily),
    bodyLarge = DefaultTypography.bodyLarge.copy(fontFamily = DmSansFontFamily),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = DmSansFontFamily),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = DmSansFontFamily),
    labelLarge = DefaultTypography.labelLarge.copy(fontFamily = DmSansFontFamily),
    labelMedium = DefaultTypography.labelMedium.copy(fontFamily = DmSansFontFamily),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = DmSansFontFamily),
)

private val DarkStudioColorScheme = darkColorScheme(
    primary = StudioColors.AccentBlue,
    onPrimary = StudioColors.AccentWhite,
    secondary = StudioColors.AccentBlueSoft,
    onSecondary = StudioColors.Background,
    background = StudioColors.Background,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.Surface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.SurfaceElevated,
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.Border,
    error = StudioColors.Danger,
    onError = StudioColors.AccentWhite,
)

@Composable
fun RetrevniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkStudioColorScheme,
        typography = RetrevniTypography,
        content = content
    )
}
