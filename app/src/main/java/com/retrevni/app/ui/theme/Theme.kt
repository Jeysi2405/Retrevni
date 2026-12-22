package com.retrevni.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object StudioColors {
    val Background = Color(0xFF09090B)
    val Surface = Color(0xFF131318)
    val SurfaceElevated = Color(0xFF1B1B22)
    val Border = Color(0xFF262630)
    val TextPrimary = Color(0xFFF7F7FA)
    val TextSecondary = Color(0xFF8E8E9E)
    val AccentWhite = Color(0xFFFFFFFF)
    val AccentMint = Color(0xFF38E8C6)
    val Danger = Color(0xFFFF5A6E)
}

private val DarkStudioColorScheme = darkColorScheme(
    primary = StudioColors.AccentWhite,
    onPrimary = StudioColors.Background,
    secondary = StudioColors.AccentMint,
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
        content = content
    )
}
