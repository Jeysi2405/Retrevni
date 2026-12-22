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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.retrevni.app.ui.theme.StudioColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Slow, electric lightning-strike download progress animation (no stop-indicator dot).
 * Renders a glowing cobalt-blue lightning bolt with a white-hot core and subtle forked
 * arcs slowly striking across the active download progress segment.
 */
@Composable
fun LightningProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val clampedTarget = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = tween(durationMillis = 620, easing = LinearEasing),
        label = "lightning_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "lightning_strike")
    // Extra-slow 4.2s electric strike cycle
    val strikePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_strike_phase"
    )
    // Calm slow electric pulse intensity
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lightning_pulse"
    )

    val trackColor = StudioColors.Border
    val softBlue = StudioColors.AccentBlueSoft

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
    ) {
        val centerY = size.height * 0.5f
        val pad = 4.dp.toPx()
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val activeEndX = pad + usableW * animatedProgress

        // Subtle dark inactive track (no end dot)
        if (activeEndX < size.width - pad) {
            drawLine(
                color = trackColor,
                start = Offset(activeEndX, centerY),
                end = Offset(size.width - pad, centerY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val activeW = (activeEndX - pad).coerceAtLeast(0f)
        if (activeW > 4f) {
            // Deterministic jagged lightning bolt segments that slowly morph across the strike cycle
            val segmentCount = (activeW / 18.dp.toPx()).toInt().coerceIn(5, 22)
            val mainBolt = Path()
            val branchPath = Path()
            val maxJitter = 7.5.dp.toPx()
            val phaseRad = strikePhase * (2.0 * PI)

            var prevX = pad
            var prevY = centerY
            mainBolt.moveTo(prevX, prevY)

            for (i in 1..segmentCount) {
                val frac = i.toFloat() / segmentCount.toFloat()
                val x = pad + activeW * frac
                val edgeEnvelope = sin(frac * PI).toFloat().coerceIn(0f, 1f)
                // Jagged deterministic electric displacement
                val h1 = sin(i * 2.7 + phaseRad * 2.0).toFloat()
                val h2 = sin(i * 5.9 - phaseRad * 3.0).toFloat()
                val y = if (i == segmentCount) {
                    centerY
                } else {
                    centerY + (h1 * 0.65f + h2 * 0.35f) * maxJitter * edgeEnvelope
                }

                mainBolt.lineTo(x, y)

                // Add subtle small electric fork branches at key vertices
                if (i % 4 == 2 && i < segmentCount - 1 && edgeEnvelope > 0.35f) {
                    val branchDir = if (h1 >= 0f) 1f else -1f
                    val branchLen = 8.dp.toPx() * edgeEnvelope
                    branchPath.moveTo(x, y)
                    branchPath.lineTo(x + branchLen * 0.65f, y + branchDir * branchLen * 0.75f)
                }

                prevX = x
                prevY = y
            }

            // 1. Soft wide cobalt electric aura glow
            drawPath(
                path = mainBolt,
                color = StudioColors.AccentBlue.copy(alpha = 0.32f * pulse),
                style = Stroke(
                    width = 9.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Miter
                )
            )

            // 2. Crisp electric blue lightning stroke
            drawPath(
                path = mainBolt,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        StudioColors.AccentBlue,
                        softBlue,
                        Color.White.copy(alpha = 0.95f)
                    ),
                    startX = pad,
                    endX = activeEndX
                ),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Miter
                )
            )

            // 3. Thin secondary fork arcs
            drawPath(
                path = branchPath,
                color = softBlue.copy(alpha = 0.55f * pulse),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 4. White-hot inner electric filament moving slowly down the bolt
            val flashPos = pad + activeW * strikePhase
            drawPath(
                path = mainBolt,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.92f * pulse),
                        Color.Transparent
                    ),
                    startX = (flashPos - activeW * 0.35f).coerceAtLeast(pad),
                    endX = (flashPos + activeW * 0.35f).coerceAtMost(activeEndX)
                ),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Miter
                )
            )
        }
    }
}
