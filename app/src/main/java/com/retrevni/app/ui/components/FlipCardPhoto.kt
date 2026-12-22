package com.retrevni.app.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val GeminiEase = CubicBezierEasing(0.32f, 0.0f, 0.22f, 1.0f)

private val GeminiBlue = Color(0xFF4285F4)
private val GeminiViolet = Color(0xFF8B5CF6)
private val GeminiMagenta = Color(0xFFD946EF)
private val GeminiCyan = Color(0xFF38E8C6)
private val GeminiIndigo = Color(0xFF312E81)

/**
 * Gemini-style luminous image generation reveal for horizontal photo inversion.
 *
 * When [isInverted] changes, an iridescent blue/violet/cyan aurora nebula blooms across
 * the photo with soft focus blur, twinkling 4-point Gemini sparkles, and a rotating
 * glowing halo border. At peak luminescence (50%), the image seamlessly mirrors
 * horizontally underneath the mist and clarifies back into razor-sharp focus.
 */
@Composable
fun FlipCardPhoto(
    uri: Uri,
    isInverted: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    shape: Shape = RoundedCornerShape(20.dp),
) {
    val context = LocalContext.current

    // Displayed horizontal mirror state flips cleanly at the peak of the shimmer veil.
    var displayedInverted by remember(uri) { mutableStateOf(isInverted) }
    val progress = remember(uri) { Animatable(0f) }

    LaunchedEffect(isInverted) {
        if (isInverted == displayedInverted) return@LaunchedEffect

        // Phase 1: Luminous aurora veil blooms & softens image (0 -> 0.5)
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 0.5f,
            animationSpec = tween(durationMillis = 480, easing = GeminiEase)
        )

        // Swap mirrored pixels underneath the peak iridescent glow
        displayedInverted = isInverted

        // Phase 2: Aurora mist sweeps clear & sharpens into crisp focus (0.5 -> 1.0)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = GeminiEase)
        )
        progress.snapTo(0f)
    }

    val p = progress.value
    // Bell-curve intensity: 0 at rest, peaks smoothly at 1.0 around p = 0.5
    val intensity = if (p <= 0f || p >= 1f) 0f else sin(p * PI).toFloat().coerceIn(0f, 1f)
    val blurRadiusDp = (18f * intensity).dp
    val subtleZoom = 1f + (0.025f * intensity)

    Box(
        modifier = modifier
            .clip(shape)
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = (if (displayedInverted) -1f else 1f) * subtleZoom
                scaleY = subtleZoom
            }
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && intensity > 0.01f) {
                    Modifier.blur(
                        radius = blurRadiusDp,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                    )
                } else {
                    Modifier
                }
            )

        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uri)
                .crossfade(120)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = imageModifier
        )

        // Gemini-style iridescent aurora shimmer + sparkles + glowing perimeter halo
        if (intensity > 0.005f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val angle = p * 2f * PI.toFloat()

                // 1. Soft translucent dark-indigo frosted base so aurora colors pop cleanly
                drawRect(
                    color = GeminiIndigo.copy(alpha = 0.24f * intensity)
                )

                // 2. Swirling multi-blob aurora plasma gradients (Gemini generation look)
                val blob1Center = Offset(
                    x = w * (0.28f + 0.44f * p),
                    y = h * (0.25f + 0.22f * sin(angle))
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GeminiBlue.copy(alpha = 0.72f * intensity),
                            GeminiViolet.copy(alpha = 0.36f * intensity),
                            Color.Transparent
                        ),
                        center = blob1Center,
                        radius = maxOf(w, h) * 0.78f
                    )
                )

                val blob2Center = Offset(
                    x = w * (0.76f - 0.52f * p),
                    y = h * (0.72f - 0.24f * cos(angle))
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GeminiCyan.copy(alpha = 0.68f * intensity),
                            GeminiBlue.copy(alpha = 0.32f * intensity),
                            Color.Transparent
                        ),
                        center = blob2Center,
                        radius = maxOf(w, h) * 0.72f
                    )
                )

                val blob3Center = Offset(
                    x = w * (0.50f + 0.26f * cos(angle)),
                    y = h * (0.48f - 0.30f * sin(angle))
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GeminiMagenta.copy(alpha = 0.45f * intensity),
                            GeminiViolet.copy(alpha = 0.25f * intensity),
                            Color.Transparent
                        ),
                        center = blob3Center,
                        radius = maxOf(w, h) * 0.62f
                    )
                )

                // 3. Diagonal luminous shimmer wave sweeping across the frame
                val sweepStart = Offset(w * (p * 1.8f - 0.6f), h * (p * 1.4f - 0.5f))
                val sweepEnd = Offset(sweepStart.x + w * 0.85f, sweepStart.y + h * 0.85f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.34f * intensity),
                            GeminiCyan.copy(alpha = 0.28f * intensity),
                            Color.Transparent
                        ),
                        start = sweepStart,
                        end = sweepEnd
                    )
                )

                // 4. Twinkling 4-point Gemini sparkle stars
                drawGeminiSparkle(
                    center = Offset(w * 0.50f, h * 0.48f),
                    radius = minOf(w, h) * 0.11f * intensity,
                    alpha = 0.95f * intensity,
                    rotationDeg = p * 90f
                )
                drawGeminiSparkle(
                    center = Offset(w * 0.27f, h * 0.32f),
                    radius = minOf(w, h) * 0.055f * sin((p * 1.25f).coerceIn(0f, 1f) * PI).toFloat(),
                    alpha = 0.82f * intensity,
                    rotationDeg = -p * 110f
                )
                drawGeminiSparkle(
                    center = Offset(w * 0.74f, h * 0.64f),
                    radius = minOf(w, h) * 0.065f * sin(((p - 0.12f).coerceIn(0f, 1f)) * PI).toFloat(),
                    alpha = 0.85f * intensity,
                    rotationDeg = p * 130f
                )
                drawGeminiSparkle(
                    center = Offset(w * 0.68f, h * 0.26f),
                    radius = minOf(w, h) * 0.042f * intensity,
                    alpha = 0.70f * intensity,
                    rotationDeg = p * 75f
                )

                // 5. Rotating iridescent border glow around the photo frame
                val strokePx = 3.dp.toPx()
                val cornerPx = 20.dp.toPx()
                rotate(degrees = p * 360f) {
                    drawRoundRect(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                GeminiBlue.copy(alpha = 0.92f * intensity),
                                GeminiCyan.copy(alpha = 0.95f * intensity),
                                GeminiViolet.copy(alpha = 0.92f * intensity),
                                GeminiMagenta.copy(alpha = 0.85f * intensity),
                                GeminiBlue.copy(alpha = 0.92f * intensity),
                            )
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGeminiSparkle(
    center: Offset,
    radius: Float,
    alpha: Float,
    rotationDeg: Float,
) {
    if (radius <= 1f || alpha <= 0.01f) return
    val inner = radius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    rotate(degrees = rotationDeg, pivot = center) {
        // Soft halo behind star
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f * alpha),
                    GeminiCyan.copy(alpha = 0.20f * alpha),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.45f
            ),
            radius = radius * 1.45f,
            center = center
        )
        drawPath(path = path, color = Color.White.copy(alpha = alpha))
    }
}
