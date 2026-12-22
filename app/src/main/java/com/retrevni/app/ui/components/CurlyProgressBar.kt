package com.retrevni.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.retrevni.app.ui.theme.StudioColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated curly (wavy) progress bar with NO stop-indicator dot at the end.
 */
@Composable
fun CurlyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = StudioColors.AccentBlue,
    trackColor: Color = StudioColors.Border,
    strokeWidth: Dp = 3.5.dp,
    amplitude: Dp = 3.5.dp,
    wavelength: Dp = 26.dp,
) {
    val clampedTarget = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = tween(durationMillis = 160, easing = LinearEasing),
        label = "curly_progress_value"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "curly_wave_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "curly_phase_rad"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitude * 2 + strokeWidth + 4.dp)
    ) {
        val centerY = size.height * 0.5f
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val wavePx = wavelength.toPx().coerceAtLeast(8f)
        val halfStroke = strokePx * 0.5f
        val usableWidth = (size.width - strokePx).coerceAtLeast(1f)
        val activeEndX = halfStroke + usableWidth * animatedProgress

        // Subtle straight inactive track (only after active curve, no dot at end)
        if (activeEndX < size.width - halfStroke) {
            drawLine(
                color = trackColor,
                start = Offset(activeEndX, centerY),
                end = Offset(size.width - halfStroke, centerY),
                strokeWidth = strokePx * 0.85f,
                cap = StrokeCap.Round
            )
        }

        // Smooth animated curly sine wave along the active progress segment
        val activeWidth = (activeEndX - halfStroke).coerceAtLeast(0f)
        if (activeWidth > 1f) {
            val path = Path()
            val stepPx = 2.5f
            var x = halfStroke
            var first = true
            while (x <= activeEndX) {
                // Softly taper amplitude near the very start and end for clean round caps
                val distFromStart = (x - halfStroke).coerceAtLeast(0f)
                val distFromEnd = (activeEndX - x).coerceAtLeast(0f)
                val edgeFade = (minOf(distFromStart, distFromEnd) / (wavePx * 0.35f)).coerceIn(0f, 1f)
                val y = centerY + sin((x / wavePx) * (2.0 * PI) - phase).toFloat() * ampPx * edgeFade
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += stepPx
            }
            path.lineTo(activeEndX, centerY)

            drawPath(
                path = path,
                color = activeColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
