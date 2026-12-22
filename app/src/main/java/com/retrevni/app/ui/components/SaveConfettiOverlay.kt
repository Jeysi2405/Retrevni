package com.retrevni.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.retrevni.app.ui.theme.StudioColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val startXFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val gravity: Float,
    val widthDp: Float,
    val heightDp: Float,
    val initialAngle: Float,
    val spinSpeed: Float,
    val swayPhase: Float,
    val color: Color,
)

private val ConfettiPalette = listOf(
    StudioColors.AccentBlue,
    StudioColors.AccentBlueSoft,
    Color(0xFF93C5FD),
    Color(0xFFFFFFFF),
    Color(0xFFD4D4D8),
)

/**
 * Slow, refined confetti burst rising gently from the Save button and fluttering
 * softly down over 2.3 seconds. Non-blocking (pointer-transparent Canvas overlay).
 */
@Composable
fun SaveConfettiOverlay(
    triggerToken: Long,
    modifier: Modifier = Modifier,
) {
    if (triggerToken <= 0L) return

    val progress = remember { Animatable(1f) }
    val particles = remember(triggerToken) {
        val rng = Random(triggerToken * 7919L)
        List(46) {
            val spreadAngle = (-PI * 0.82) + rng.nextDouble() * (PI * 0.64)
            val speed = 0.42f + rng.nextFloat() * 0.58f
            ConfettiPiece(
                startXFraction = 0.25f + rng.nextFloat() * 0.50f,
                velocityX = (cos(spreadAngle) * speed * 0.52).toFloat(),
                velocityY = (sin(spreadAngle) * speed * 0.82).toFloat(),
                gravity = 0.58f + rng.nextFloat() * 0.34f,
                widthDp = 4.5f + rng.nextFloat() * 4.5f,
                heightDp = 7.5f + rng.nextFloat() * 6.5f,
                initialAngle = rng.nextFloat() * 360f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 420f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                color = ConfettiPalette[rng.nextInt(ConfettiPalette.size)]
            )
        }
    }

    LaunchedEffect(triggerToken) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2300, easing = LinearEasing)
        )
    }

    val t = progress.value
    if (t <= 0f || t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val originY = h * 0.88f

        // Smooth fade out across the final 35% of the slow fall
        val globalAlpha = when {
            t < 0.08f -> t / 0.08f
            t > 0.65f -> (1f - t) / 0.35f
            else -> 1f
        }.coerceIn(0f, 1f)

        val timeSec = t * 2.3f

        for (p in particles) {
            val sway = sin(timeSec * 3.2f + p.swayPhase) * 16f
            val x = w * p.startXFraction + (p.velocityX * w * 0.65f * timeSec) + sway
            val y = originY + (p.velocityY * h * 0.55f * timeSec) + (0.5f * p.gravity * h * 0.52f * timeSec * timeSec)

            if (y < -40f || y > h + 40f || x < -40f || x > w + 40f) continue

            val pw = p.widthDp * density
            val ph = p.heightDp * density
            val angle = p.initialAngle + p.spinSpeed * timeSec
            // Subtle 3D paper flutter scaling
            val flutter = (0.35f + 0.65f * kotlin.math.abs(cos(timeSec * 4.5f + p.swayPhase)))

            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = p.color.copy(alpha = globalAlpha * 0.92f),
                    topLeft = Offset(x - pw * 0.5f, y - (ph * flutter) * 0.5f),
                    size = Size(pw, ph * flutter),
                    cornerRadius = CornerRadius(pw * 0.35f, pw * 0.35f)
                )
            }
        }
    }
}
