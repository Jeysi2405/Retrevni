package com.retrevni.app.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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

private const val INVERT_DURATION_MS = 500
private val CrispEase = CubicBezierEasing(0.22f, 0.0f, 0.18f, 1.0f)

/**
 * Refined Skia AGSL fragment shader for the 0.5s diagonal halftone dot-matrix sweep.
 * Crisp monochrome silver-graphite lattice with ultra-subtle optical edge dispersion.
 */
private const val HALFTONE_MATRIX_AGSL = """
uniform float2 iResolution;
uniform float iProgress;
uniform float iAlpha;
uniform float iSpacing;

float dotMask(float2 pos, float dotRadius) {
    float2 cell = fract(pos) - 0.5;
    float d = length(cell);
    return 1.0 - smoothstep(dotRadius - 0.10, dotRadius + 0.07, d);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0, 1.0));

    // Rotate 45 degrees for fine diagonal halftone matrix
    float c = 0.70710678;
    float s = 0.70710678;
    float2 rotCoord = float2(
        fragCoord.x * c - fragCoord.y * s,
        fragCoord.x * s + fragCoord.y * c
    );
    float2 grid = rotCoord / max(iSpacing, 4.0);

    // Single swift diagonal light band sweeping crisply across the photo
    float diag = uv.x * 0.72 + uv.y * 0.68;
    float waveCenter = -0.30 + iProgress * 1.65;
    float band = exp(-pow((diag - waveCenter) * 2.6, 2.0));

    // Subtle matte charcoal edge vignette
    float2 centered = (uv - 0.5) * 1.75;
    float vignette = clamp(1.0 - dot(centered, centered) * 0.36, 0.14, 1.0);
    float light = clamp((0.20 + 0.80 * band) * vignette, 0.0, 1.0);

    // Restrained optical RGB micro-dispersion on dot edges
    float radius = mix(0.24, 0.40, light);
    float dispersion = 0.045 * (0.35 + 0.65 * light);
    float dotR = dotMask(grid + float2(dispersion, -dispersion * 0.5), radius);
    float dotG = dotMask(grid, radius);
    float dotB = dotMask(grid + float2(-dispersion, dispersion * 0.5), radius);

    float3 darkBase = float3(0.04, 0.04, 0.046);
    float3 litDots = float3(dotR, dotG, dotB) * (0.16 + 0.82 * light);
    float3 finalRgb = clamp(darkBase + litDots, 0.0, 1.0);

    float a = clamp(iAlpha, 0.0, 1.0);
    return half4(finalRgb * a, a);
}
"""

/**
 * Fast, 0.5-second diagonal halftone dot-matrix reveal strictly bounded to the photo frame.
 * Supports optional corner overlays (e.g. Original/Inverted badge and Undo button) anchored
 * directly to the photo's exact corners.
 */
@Composable
fun FlipCardPhoto(
    uri: Uri,
    isInverted: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = RoundedCornerShape(20.dp),
    onIntrinsicSizeResolved: ((width: Int, height: Int) -> Unit)? = null,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var displayedInverted by remember(uri) { mutableStateOf(isInverted) }
    val progress = remember(uri) { Animatable(0f) }

    LaunchedEffect(isInverted) {
        if (isInverted == displayedInverted) return@LaunchedEffect

        // 250ms sweep in -> swap horizontally mirrored pixels -> 250ms crisp reveal (500ms total)
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 0.5f,
            animationSpec = tween(durationMillis = INVERT_DURATION_MS / 2, easing = CrispEase)
        )

        displayedInverted = isInverted

        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = INVERT_DURATION_MS / 2, easing = CrispEase)
        )
        progress.snapTo(0f)
    }

    val p = progress.value
    val veilAlpha = if (p <= 0f || p >= 1f) 0f else sin(p * PI).toFloat().coerceIn(0f, 1f)
    val blurRadiusDp = (10f * veilAlpha).dp
    val dotSpacingPx = with(density) { 4.8.dp.toPx() }

    Box(
        modifier = modifier.clip(shape)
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
                .crossfade(100)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            onSuccess = { success ->
                val intrinsic = success.painter.intrinsicSize
                if (intrinsic.width > 0f && intrinsic.height > 0f) {
                    onIntrinsicSizeResolved?.invoke(
                        intrinsic.width.toInt(),
                        intrinsic.height.toInt()
                    )
                }
            },
            modifier = imageModifier
        )

        if (veilAlpha > 0.005f) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = remember { RuntimeShader(HALFTONE_MATRIX_AGSL) }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iProgress", p)
                    shader.setFloatUniform("iAlpha", veilAlpha * 0.92f)
                    shader.setFloatUniform("iSpacing", dotSpacingPx)
                    drawRect(brush = ShaderBrush(shader))
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val alpha = veilAlpha * 0.90f
                    drawRect(color = Color(0xFF0A0A0D).copy(alpha = alpha))

                    val step = dotSpacingPx * 1.45f
                    val cols = (size.width / step).toInt() + 1
                    val rows = (size.height / step).toInt() + 1
                    val waveCenter = -0.30f + p * 1.65f

                    for (r in 0..rows) {
                        val y = r * step
                        val ny = y / size.height.coerceAtLeast(1f)
                        val rowOffset = if (r % 2 == 0) 0f else step * 0.5f
                        for (cIdx in 0..cols) {
                            val x = cIdx * step + rowOffset
                            val nx = x / size.width.coerceAtLeast(1f)
                            val diag = nx * 0.72f + ny * 0.68f
                            val band = exp(-((diag - waveCenter) * 2.6f).pow(2)).toFloat()
                            val light = (0.18f + 0.82f * band).coerceIn(0f, 1f)
                            val dotRadius = step * (0.14f + 0.15f * light)
                            drawCircle(
                                color = Color.White.copy(alpha = (0.16f + 0.72f * light) * alpha),
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }
        }

        overlayContent?.invoke(this)
    }
}
