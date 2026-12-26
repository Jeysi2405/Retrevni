package com.retrevni.app.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.retrevni.app.engine.JpegTransformOp
import com.retrevni.app.engine.OrientationMath
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val INVERT_DURATION_MS = 500
private val CrispEase = CubicBezierEasing(0.22f, 0.0f, 0.18f, 1.0f)

private const val BW_DOT_MATRIX_AGSL = """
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

    float c = 0.70710678;
    float s = 0.70710678;
    float2 rotCoord = float2(
        fragCoord.x * c - fragCoord.y * s,
        fragCoord.x * s + fragCoord.y * c
    );
    float2 grid = rotCoord / max(iSpacing, 4.0);

    float diag = uv.x * 0.72 + uv.y * 0.68;
    float waveCenter = -0.30 + iProgress * 1.65;
    float band = exp(-pow((diag - waveCenter) * 2.6, 2.0));

    float2 centered = (uv - 0.5) * 1.75;
    float vignette = clamp(1.0 - dot(centered, centered) * 0.36, 0.14, 1.0);
    float light = clamp((0.18 + 0.82 * band) * vignette, 0.0, 1.0);

    float radius = mix(0.22, 0.41, light);
    float dotVal = dotMask(grid, radius);

    float luma = clamp(0.03 + dotVal * (0.14 + 0.84 * light), 0.0, 1.0);
    float a = clamp(iAlpha, 0.0, 1.0);
    return half4(luma * a, luma * a, luma * a, a);
}
"""

/**
 * Photo-bounded lossless transform preview supporting:
 * - Pure black-and-white 0.5s dot-matrix transition across all 8 D4 symmetries
 * - Instant [peekOriginal] on hold
 * - Optional interactive Split-Slider Before/After Loupe
 * - Optional 2-finger Pinch-to-Zoom & Pan
 */
@Composable
fun FlipCardPhoto(
    uri: Uri,
    transformOp: JpegTransformOp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    peekOriginal: Boolean = false,
    splitCompareEnabled: Boolean = false,
    splitFraction: Float = 0.5f,
    onSplitFractionChange: (Float) -> Unit = {},
    zoomEnabled: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = RoundedCornerShape(20.dp),
    onIntrinsicSizeResolved: ((width: Int, height: Int) -> Unit)? = null,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var displayedOp by remember(uri) { mutableStateOf(transformOp) }
    val progress = remember(uri) { Animatable(0f) }

    var zoomScale by remember(uri, transformOp) { mutableFloatStateOf(1f) }
    var panOffset by remember(uri, transformOp) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(transformOp) {
        if (transformOp == displayedOp) return@LaunchedEffect

        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 0.5f,
            animationSpec = tween(durationMillis = INVERT_DURATION_MS / 2, easing = CrispEase)
        )

        displayedOp = transformOp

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

    val effectiveOp = if (peekOriginal) JpegTransformOp.NONE else displayedOp
    val showSplit = splitCompareEnabled && !peekOriginal && displayedOp != JpegTransformOp.NONE

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .then(
                if (zoomEnabled && !showSplit) {
                    Modifier
                        .pointerInput(uri, transformOp) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.15f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.5f
                                        panOffset = Offset.Zero
                                    }
                                }
                            )
                        }
                        .pointerInput(uri, transformOp) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    if (pointerCount >= 2 || zoomScale > 1.01f) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val nextZoom = (zoomScale * zoomChange).coerceIn(1f, 5f)
                                        val maxX = (size.width * (nextZoom - 1f)) / 2f
                                        val maxY = (size.height * (nextZoom - 1f)) / 2f
                                        val nextPan = if (nextZoom <= 1.01f) {
                                            Offset.Zero
                                        } else {
                                            Offset(
                                                x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                        }
                                        zoomScale = nextZoom
                                        panOffset = nextPan
                                        if (pointerCount >= 2 || nextZoom > 1.01f) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        val boxW = maxWidth
        val boxH = maxHeight
        val boxWPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        val smoothZoom by animateFloatAsState(
            targetValue = zoomScale,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "photo_double_tap_zoom"
        )
        val smoothPanX by animateFloatAsState(
            targetValue = panOffset.x,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "photo_double_tap_pan_x"
        )
        val smoothPanY by animateFloatAsState(
            targetValue = panOffset.y,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "photo_double_tap_pan_y"
        )

        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && veilAlpha > 0.01f) {
            Modifier.blur(radius = blurRadiusDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }

        val zoomModifier = Modifier.graphicsLayer {
            scaleX = smoothZoom
            scaleY = smoothZoom
            translationX = smoothPanX
            translationY = smoothPanY
        }

        if (showSplit) {
            // Left side: Original photo (clipped to 0..splitFraction)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(uri)
                        .crossfade(100)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Right side: Transformed photo (clipped to splitFraction..1)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(left = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                TransformedAsyncPhoto(
                    uri = uri,
                    op = displayedOp,
                    boxW = boxW,
                    boxH = boxH,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    extraModifier = blurModifier,
                    onIntrinsicSizeResolved = onIntrinsicSizeResolved
                )
            }

            // Clean vertical split outline line ONLY (no slider icon knob on the photo)
            val dividerX = (boxWPx * splitFraction).roundToInt()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uri, showSplit, splitFraction) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val next = (splitFraction + dragAmount / boxWPx).coerceIn(0.05f, 0.95f)
                            onSplitFractionChange(next)
                        }
                    }
            ) {
                // Razor-thin contrast shadow + crisp hairline white vertical outline
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dividerX - 1, 0) }
                        .width(1.75.dp)
                        .fillMaxHeight()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dividerX, 0) }
                        .width(0.9.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.95f))
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(zoomModifier),
                contentAlignment = Alignment.Center
            ) {
                TransformedAsyncPhoto(
                    uri = uri,
                    op = effectiveOp,
                    boxW = boxW,
                    boxH = boxH,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    extraModifier = blurModifier,
                    onIntrinsicSizeResolved = onIntrinsicSizeResolved
                )
            }
        }

        // Pure black-and-white halftone dot-matrix sweep overlay
        if (veilAlpha > 0.005f) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = remember { RuntimeShader(BW_DOT_MATRIX_AGSL) }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iProgress", p)
                    shader.setFloatUniform("iAlpha", veilAlpha * 0.94f)
                    shader.setFloatUniform("iSpacing", dotSpacingPx)
                    drawRect(brush = ShaderBrush(shader))
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val alpha = veilAlpha * 0.92f
                    drawRect(color = Color.Black.copy(alpha = alpha))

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
                            val light = (0.16f + 0.84f * band).coerceIn(0f, 1f)
                            val dotRadius = step * (0.13f + 0.16f * light)
                            drawCircle(
                                color = Color.White.copy(alpha = (0.14f + 0.82f * light) * alpha),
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

@Composable
private fun TransformedAsyncPhoto(
    uri: Uri,
    op: JpegTransformOp,
    boxW: androidx.compose.ui.unit.Dp,
    boxH: androidx.compose.ui.unit.Dp,
    contentDescription: String?,
    contentScale: ContentScale,
    extraModifier: Modifier,
    onIntrinsicSizeResolved: ((width: Int, height: Int) -> Unit)?,
) {
    val context = LocalContext.current
    val layer = OrientationMath.toLayerTransform(op)
    val layoutModifier = if (op.swapsDimensions) {
        Modifier.requiredSize(width = boxH, height = boxW)
    } else {
        Modifier.fillMaxSize()
    }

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
        modifier = layoutModifier
            .graphicsLayer {
                scaleX = layer.scaleX
                scaleY = layer.scaleY
                rotationZ = layer.rotationZ
            }
            .then(extraModifier)
    )
}
