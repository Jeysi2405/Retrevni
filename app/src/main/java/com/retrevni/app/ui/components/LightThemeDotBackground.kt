package com.retrevni.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.retrevni.app.ui.theme.LocalStudioColors

/**
 * Subtle architectural mini-dot matrix canvas rendered behind both Dark Mode and Light Mode screens.
 */
@Composable
fun LightThemeDotBackground(modifier: Modifier = Modifier) {
    val isDark = LocalStudioColors.current.isDark
    val dotColor = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.28f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val spacing = 18.dp.toPx()
        val radius = 1.05.dp.toPx()

        var y = spacing * 0.5f
        while (y < size.height) {
            var x = spacing * 0.5f
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(x, y)
                )
                x += spacing
            }
            y += spacing
        }
    }
}
