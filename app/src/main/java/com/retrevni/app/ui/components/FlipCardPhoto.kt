package com.retrevni.app.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.retrevni.app.engine.JpegTransformOp
import com.retrevni.app.engine.OrientationMath
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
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
    allowPeekOriginal: Boolean = false,
    onPeekOriginalChanged: (Boolean) -> Unit = {},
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
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var displayedOp by remember(uri) { mutableStateOf(transformOp) }
    var activeMotionAxis by remember(uri) { mutableStateOf(FlipAxisMotion.GENERIC) }
    val progress = remember(uri) { Animatable(0f) }

    val zoomAnim = remember(uri, transformOp) { Animatable(1f) }
    val panXAnim = remember(uri, transformOp) { Animatable(0f) }
    val panYAnim = remember(uri, transformOp) { Animatable(0f) }
    var activeGesture by remember(uri, transformOp) { mutableStateOf(false) }
    var liveZoom by remember(uri, transformOp) { mutableFloatStateOf(1f) }
    var livePan by remember(uri, transformOp) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(transformOp) {
        if (transformOp == displayedOp) return@LaunchedEffect

        activeMotionAxis = MotionMath.inferTransformAxis(displayedOp, transformOp)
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

    val isFlipAnimating = p > 0.001f && p < 0.999f
    val halfT = if (p < 0.5f) (p / 0.5f) else ((p - 0.5f) / 0.5f)
    val axisKick = if (!isFlipAnimating) {
        0f
    } else if (p < 0.5f) {
        sin(halfT * PI * 0.5).toFloat()
    } else {
        -cos(halfT * PI * 0.5).toFloat()
    }
    val axisRotY = when (activeMotionAxis) {
        FlipAxisMotion.HORIZONTAL_FLIP -> 26f * axisKick
        FlipAxisMotion.GENERIC -> 14f * axisKick
        else -> 0f
    }
    val axisRotX = if (activeMotionAxis == FlipAxisMotion.VERTICAL_FLIP) -24f * axisKick else 0f
    val axisRotZ = when (activeMotionAxis) {
        FlipAxisMotion.ROTATE_CW -> 16f * axisKick
        FlipAxisMotion.ROTATE_CCW -> -16f * axisKick
        else -> 0f
    }
    val depthScale = 1f - 0.045f * veilAlpha

    val effectiveOp = if (peekOriginal) JpegTransformOp.NONE else displayedOp
    val showSplit = splitCompareEnabled && !peekOriginal && displayedOp != JpegTransformOp.NONE

    val latestZoomEnabled by rememberUpdatedState(zoomEnabled && !showSplit)
    val latestAllowPeek by rememberUpdatedState(allowPeekOriginal && !showSplit)
    val latestOnPeekChanged by rememberUpdatedState(onPeekOriginalChanged)

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                if (isFlipAnimating) {
                    cameraDistance = 14f * density.density
                    rotationY = axisRotY
                    rotationX = axisRotX
                    rotationZ = axisRotZ
                    scaleX = depthScale
                    scaleY = depthScale
                }
            }
            .clip(shape)
            .then(
                if ((zoomEnabled || allowPeekOriginal) && !showSplit) {
                    Modifier
                        .pointerInput(uri, transformOp) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                var multiTouch = false
                                var panningZoomed = false
                                var isPeeking = false
                                val startZoom = zoomAnim.value
                                var rawPinchZoom = startZoom
                                val downPos = firstDown.position
                                val slop = viewConfiguration.touchSlop

                                var peekJob: Job? = if (latestAllowPeek && startZoom <= 1.02f) {
                                    scope.launch {
                                        delay(175L)
                                        isPeeking = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnPeekChanged(true)
                                    }
                                } else {
                                    null
                                }

                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val pressed = event.changes.filter { it.pressed }

                                    if (pressed.size >= 2) {
                                        peekJob?.cancel()
                                        peekJob = null
                                        if (isPeeking) {
                                            isPeeking = false
                                            latestOnPeekChanged(false)
                                        }
                                        if (latestZoomEnabled) {
                                            if (!activeGesture) {
                                                liveZoom = zoomAnim.value
                                                rawPinchZoom = zoomAnim.value
                                                livePan = Offset(panXAnim.value, panYAnim.value)
                                                activeGesture = true
                                            }
                                            multiTouch = true
                                            val zoomDelta = event.calculateZoom()
                                            val panDelta = event.calculatePan()
                                            val centroid = event.calculateCentroid(useCurrent = true)
                                            if (zoomDelta.isFinite() && zoomDelta > 0f) {
                                                val oldZ = liveZoom
                                                rawPinchZoom = (rawPinchZoom * zoomDelta).coerceIn(0.45f, 7.5f)
                                                val nextZ = MotionMath.applyElasticZoom(rawPinchZoom, 1f, 5f)
                                                val panZ = nextZ.coerceIn(1f, 5f)
                                                val maxX = (size.width * (panZ - 1f)) / 2f
                                                val maxY = (size.height * (panZ - 1f)) / 2f
                                                val center = Offset(size.width / 2f, size.height / 2f)
                                                val cRel = if (centroid != Offset.Unspecified) centroid - center else Offset.Zero
                                                val scaleFactor = if (oldZ > 0f) nextZ / oldZ else 1f
                                                val rawPan = livePan + panDelta + (cRel - livePan) * (1f - scaleFactor)
                                                liveZoom = nextZ
                                                livePan = if (nextZ <= 1.01f) {
                                                    Offset.Zero
                                                } else {
                                                    Offset(
                                                        x = rawPan.x.coerceIn(-maxX, maxX),
                                                        y = rawPan.y.coerceIn(-maxY, maxY)
                                                    )
                                                }
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    } else if (pressed.size == 1) {
                                        val single = pressed.first()
                                        val moved = (single.position - downPos).getDistance()
                                        if (moved > slop && !isPeeking) {
                                            peekJob?.cancel()
                                            peekJob = null
                                        }
                                        if (multiTouch) {
                                            // Keep consuming until final finger lifts after pinch
                                            event.changes.forEach { it.consume() }
                                        } else if (latestZoomEnabled && (startZoom > 1.02f || (activeGesture && liveZoom > 1.02f))) {
                                            val panDelta = event.calculatePan()
                                            if (!panningZoomed && moved > slop * 0.45f) {
                                                panningZoomed = true
                                                if (!activeGesture) {
                                                    liveZoom = zoomAnim.value
                                                    rawPinchZoom = zoomAnim.value
                                                    livePan = Offset(panXAnim.value, panYAnim.value)
                                                    activeGesture = true
                                                }
                                            }
                                            if (panningZoomed) {
                                                val z = liveZoom.coerceIn(1f, 5f)
                                                val maxX = (size.width * (z - 1f)) / 2f
                                                val maxY = (size.height * (z - 1f)) / 2f
                                                livePan = Offset(
                                                    x = (livePan.x + panDelta.x).coerceIn(-maxX, maxX),
                                                    y = (livePan.y + panDelta.y).coerceIn(-maxY, maxY)
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        } else if (isPeeking) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    } else if (multiTouch || panningZoomed || isPeeking) {
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })

                                peekJob?.cancel()
                                if (isPeeking) {
                                    isPeeking = false
                                    latestOnPeekChanged(false)
                                }

                                if (activeGesture) {
                                    val finalZoom = liveZoom
                                    val finalPan = livePan
                                    scope.launch {
                                        zoomAnim.snapTo(finalZoom)
                                        panXAnim.snapTo(finalPan.x)
                                        panYAnim.snapTo(finalPan.y)
                                        activeGesture = false
                                        val elasticSpec = spring<Float>(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                        if (finalZoom < 1.04f) {
                                            launch { zoomAnim.animateTo(1f, elasticSpec) }
                                            launch { panXAnim.animateTo(0f, elasticSpec) }
                                            launch { panYAnim.animateTo(0f, elasticSpec) }
                                        } else if (finalZoom > 5f) {
                                            val maxX = (size.width * 4f) / 2f
                                            val maxY = (size.height * 4f) / 2f
                                            launch { zoomAnim.animateTo(5f, elasticSpec) }
                                            launch { panXAnim.animateTo(finalPan.x.coerceIn(-maxX, maxX), elasticSpec) }
                                            launch { panYAnim.animateTo(finalPan.y.coerceIn(-maxY, maxY), elasticSpec) }
                                        }
                                    }
                                }
                            }
                        }
                        .pointerInput(uri, transformOp) {
                            detectTapGestures(
                                onDoubleTap = { tapOffset ->
                                    if (!latestZoomEnabled) return@detectTapGestures
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val currentZ = if (activeGesture) liveZoom else zoomAnim.value
                                    val spec = spring<Float>(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    if (currentZ > 1.15f) {
                                        scope.launch {
                                            activeGesture = false
                                            launch { zoomAnim.animateTo(1f, spec) }
                                            launch { panXAnim.animateTo(0f, spec) }
                                            launch { panYAnim.animateTo(0f, spec) }
                                        }
                                    } else {
                                        val targetZ = 2.5f
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        val maxX = (size.width * (targetZ - 1f)) / 2f
                                        val maxY = (size.height * (targetZ - 1f)) / 2f
                                        val rel = tapOffset - center
                                        val targetX = (rel.x * (1f - targetZ)).coerceIn(-maxX, maxX)
                                        val targetY = (rel.y * (1f - targetZ)).coerceIn(-maxY, maxY)
                                        scope.launch {
                                            activeGesture = false
                                            launch { zoomAnim.animateTo(targetZ, spec) }
                                            launch { panXAnim.animateTo(targetX, spec) }
                                            launch { panYAnim.animateTo(targetY, spec) }
                                        }
                                    }
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )
    ) {
        val boxW = maxWidth
        val boxH = maxHeight
        val boxWPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        val renderZoom = if (activeGesture) liveZoom else zoomAnim.value
        val renderPanX = if (activeGesture) livePan.x else panXAnim.value
        val renderPanY = if (activeGesture) livePan.y else panYAnim.value

        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && veilAlpha > 0.01f) {
            Modifier.blur(radius = blurRadiusDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }

        val zoomModifier = Modifier.graphicsLayer {
            scaleX = renderZoom
            scaleY = renderZoom
            translationX = renderPanX
            translationY = renderPanY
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
