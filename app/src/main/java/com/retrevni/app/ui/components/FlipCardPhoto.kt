package com.retrevni.app.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

private const val INVERT_DURATION_MS = 3000

/**
 * Skia AGSL fragment shader reproducing the diagonal halftone dot-matrix light wave
 * with subtle optical RGB chromatic fringing (API 33+).
 */
private const val HALFTONE_MATRIX_AGSL = """
uniform float2 iResolution;
uniform float iProgress;
uniform float iAlpha;
uniform float iSpacing;

float dotMask(float2 pos, float dotRadius) {
    float2 cell = fract(pos) - 0.5;
    float d = length(cell);
    return 1.0 - smoothstep(dotRadius - 0.12, dotRadius + 0.08, d);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0, 1.0));

    // Rotate 45 degrees for diagonal dot-matrix lattice
    float c = 0.70710678;
    float s = 0.70710678;
    float2 rotCoord = float2(
        fragCoord.x * c - fragCoord.y * s,
        fragCoord.x * s + fragCoord.y * c
    );
    float2 grid = rotCoord / max(iSpacing, 4.0);

    // Sweeping broad diagonal silver-white light bands across the frame
    float diag = uv.x * 0.72 + uv.y * 0.68;
    float waveCenter1 = -0.35 + iProgress * 1.75;
    float waveCenter2 = 1.35 - iProgress * 1.55;
    float band1 = exp(-pow((diag - waveCenter1) * 2.35, 2.0));
    float band2 = exp(-pow((diag - waveCenter2) * 2.8, 2.0)) * 0.55;

    // Subtle organic top-right / bottom-left diagonal sheen matching Gemini matrix feel
    float baseWave = 0.24 + 0.76 * clamp(band1 + band2, 0.0, 1.0);

    // Gentle dark edge vignette so corners remain deep matte charcoal
    float2 centered = (uv - 0.5) * 1.85;
    float vignette = clamp(1.0 - dot(centered, centered) * 0.42, 0.08, 1.0);
    float light = clamp(baseWave * vignette, 0.0, 1.0);

    // Subtle RGB chromatic dispersion along the dot-matrix lattice
    float radius = mix(0.24, 0.42, light);
    float dispersion = 0.068 * (0.45 + 0.55 * light);
    float dotR = dotMask(grid + float2(dispersion, -dispersion * 0.5), radius);
    float dotG = dotMask(grid, radius);
    float dotB = dotMask(grid + float2(-dispersion, dispersion * 0.6), radius);

    // Deep dark charcoal backing with luminous silver-white + subtle iridescent prism tint
    float3 darkBase = float3(0.035, 0.035, 0.042);
    float3 dotColor = float3(dotR, dotG, dotB);

    // Subtle chromatic shimmer tint on highlights
    float3 prismTint = float3(
        0.95 + 0.12 * sin(diag * 6.0 + iProgress * 8.0),
        0.96 + 0.08 * sin(diag * 6.0 + iProgress * 8.0 + 2.1),
        1.00 + 0.12 * sin(diag * 6.0 + iProgress * 8.0 + 4.2)
    );

    float3 litDots = dotColor * prismTint * (0.14 + 0.84 * light);
    float3 finalRgb = clamp(darkBase + litDots, 0.0, 1.0);

    // Premultiplied alpha output for Skia AGSL
    float a = clamp(iAlpha, 0.0, 1.0);
    return half4(finalRgb * a, a);
}
"""

/**
 * 3-second Gemini-style diagonal halftone dot-matrix reveal for horizontal photo inversion.
 *
 * Uses a GPU-accelerated Skia AGSL RuntimeShader on Android 13+ (API 33+) and a clean
 * Canvas halftone fallback on Android 8–12 (API 26–32).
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
    val density = LocalDensity.current

    var displayedInverted by remember(uri) { mutableStateOf(isInverted) }
    val progress = remember(uri) { Animatable(0f) }

    LaunchedEffect(isInverted) {
        if (isInverted == displayedInverted) return@LaunchedEffect

        // First half (0 -> 0.5 = 1500ms): halftone matrix fades in & sweeps across photo
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 0.5f,
            animationSpec = tween(durationMillis = INVERT_DURATION_MS / 2, easing = LinearEasing)
        )

        // Swap horizontally mirrored pixels underneath full dot-matrix veil
        displayedInverted = isInverted

        // Second half (0.5 -> 1.0 = 1500ms): wave completes & dot-matrix clears to sharp photo
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = INVERT_DURATION_MS / 2, easing = LinearEasing)
        )
        progress.snapTo(0f)
    }

    val p = progress.value
    // Smooth trapezoid envelope: 0->1 over first 18%, full rich matrix through middle, 1->0 over last 24%
    val veilAlpha = when {
        p <= 0f || p >= 1f -> 0f
        p < 0.18f -> sin((p / 0.18f) * (PI / 2.0)).toFloat()
        p > 0.76f -> sin(((1f - p) / 0.24f) * (PI / 2.0)).toFloat()
        else -> 1f
    }.coerceIn(0f, 1f)

    val blurRadiusDp = (16f * veilAlpha).dp
    val dotSpacingPx = with(density) { 5.2.dp.toPx() }

    Box(
        modifier = modifier
            .clip(shape)
    ) {
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = if (displayedInverted) -1f else 1f
            }
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && veilAlpha > 0.01f) {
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

        if (veilAlpha > 0.005f) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = remember { RuntimeShader(HALFTONE_MATRIX_AGSL) }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iProgress", p)
                    shader.setFloatUniform("iAlpha", veilAlpha * 0.94f)
                    shader.setFloatUniform("iSpacing", dotSpacingPx)
                    drawRect(brush = ShaderBrush(shader))
                }
            } else {
                // Clean Canvas halftone dot-matrix fallback for Android 8–12
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val alpha = veilAlpha * 0.92f
                    drawRect(color = Color(0xFF0A0A0D).copy(alpha = alpha))

                    val step = dotSpacingPx * 1.45f
                    val cols = (size.width / step).toInt() + 1
                    val rows = (size.height / step).toInt() + 1
                    val waveCenter = -0.35f + p * 1.75f

                    for (r in 0..rows) {
                        val y = r * step
                        val ny = y / size.height.coerceAtLeast(1f)
                        val rowOffset = if (r % 2 == 0) 0f else step * 0.5f
                        for (cIdx in 0..cols) {
                            val x = cIdx * step + rowOffset
                            val nx = x / size.width.coerceAtLeast(1f)
                            val diag = nx * 0.72f + ny * 0.68f
                            val band = exp(-((diag - waveCenter) * 2.3f).pow(2)).toFloat()
                            val light = (0.18f + 0.82f * band).coerceIn(0f, 1f)
                            val dotRadius = step * (0.14f + 0.16f * light)
                            drawCircle(
                                color = Color.White.copy(alpha = (0.15f + 0.72f * light) * alpha),
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }
        }
    }
}
