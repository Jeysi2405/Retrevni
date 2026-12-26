package com.retrevni.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThreeVertical
import com.retrevni.app.ui.theme.LocalStudioColors
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.delay

object StudioMotion {
    val ScreenEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val ExitEase = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

/**
 * Reliable 2-finger pinch-to-change grid column count on [PointerEventPass.Initial] so child
 * LazyVerticalGrid scroll, drag-to-select, and tile clicks never steal or break pinch gestures.
 * Spreading fingers apart (zoom in) increases columns up to [maxColumns];
 * pinching fingers together (zoom out) decreases columns down to [minColumns].
 */
fun Modifier.pinchGridColumns(
    columnCount: Int,
    minColumns: Int = 2,
    maxColumns: Int = 5,
    enabled: Boolean = true,
    onLiveScaleChange: (Float) -> Unit,
    onColumnCountChange: (Int) -> Unit,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val latestColumnCount by rememberUpdatedState(columnCount)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnLiveScale by rememberUpdatedState(onLiveScaleChange)
    val latestOnColumnChange by rememberUpdatedState(onColumnCountChange)

    this.pointerInput(minColumns, maxColumns) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var pinchAccum = 1f
            var multiTouchActive = false
            var hitBoundaryHaptic = false

            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (!latestEnabled) continue
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount >= 2) {
                    multiTouchActive = true
                    val zoomDelta = event.calculateZoom()
                    if (zoomDelta.isFinite() && zoomDelta > 0f && zoomDelta != 1f) {
                        pinchAccum *= zoomDelta
                        val atMin = latestColumnCount <= minColumns
                        val atMax = latestColumnCount >= maxColumns

                        if (pinchAccum >= 1.15f && !atMax) {
                            latestOnColumnChange(latestColumnCount + 1)
                            pinchAccum = 1f
                            hitBoundaryHaptic = false
                            latestOnLiveScale(1f)
                        } else if (pinchAccum <= 0.86f && !atMin) {
                            latestOnColumnChange(latestColumnCount - 1)
                            pinchAccum = 1f
                            hitBoundaryHaptic = false
                            latestOnLiveScale(1f)
                        } else {
                            if (!hitBoundaryHaptic && ((atMax && pinchAccum >= 1.15f) || (atMin && pinchAccum <= 0.86f))) {
                                hitBoundaryHaptic = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnLiveScale(
                                MotionMath.applyGridBoundaryResistance(
                                    pinchAccum = pinchAccum,
                                    atMinColumns = atMin,
                                    atMaxColumns = atMax
                                )
                            )
                        }
                    }
                    event.changes.forEach { it.consume() }
                } else if (multiTouchActive) {
                    event.changes.forEach { it.consume() }
                    latestOnLiveScale(1f)
                }
            } while (event.changes.any { it.pressed })

            if (multiTouchActive) {
                latestOnLiveScale(1f)
            }
        }
    }
}

/**
 * Vertical odometer-style rolling counter that rolls only the digits that change,
 * sliding upward when increasing and downward when decreasing.
 */
@Composable
fun AnimatedRollingCounter(
    count: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    fontWeight: FontWeight? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    var previousCount by remember { mutableIntStateOf(count) }
    val increasing = count >= previousCount
    SideEffect {
        previousCount = count
    }

    val resolvedStyle = style.copy(
        color = color,
        fontWeight = fontWeight ?: style.fontWeight,
        fontSize = if (fontSize != TextUnit.Unspecified) fontSize else style.fontSize
    )
    val digits = count.toString()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.animateContentSize(
            animationSpec = tween(durationMillis = 180, easing = StudioMotion.ScreenEase)
        )
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = resolvedStyle,
                maxLines = 1
            )
        }

        digits.forEachIndexed { index, digit ->
            val placeKey = digits.length - 1 - index
            key(placeKey) {
                AnimatedContent(
                    targetState = digit,
                    transitionSpec = {
                        val dir = if (increasing) 1 else -1
                        (slideInVertically(tween(220, easing = StudioMotion.ScreenEase)) { fullHeight -> dir * fullHeight } +
                            fadeIn(tween(180)))
                            .togetherWith(
                                slideOutVertically(tween(180, easing = StudioMotion.ExitEase)) { fullHeight -> -dir * fullHeight } +
                                    fadeOut(tween(130))
                            )
                            .using(SizeTransform(clip = true))
                    },
                    label = "rolling_digit_$placeKey"
                ) { ch ->
                    Text(
                        text = ch.toString(),
                        style = resolvedStyle,
                        maxLines = 1
                    )
                }
            }
        }

        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                style = resolvedStyle,
                maxLines = 1
            )
        }
    }
}

/**
 * Applies a crisp, tactile spring press-down tied to [interactionSource] without excessive wobble.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smooth zero-wobble entrance rise + subtle scale settle when a screen section enters composition.
 */
fun Modifier.staggeredPopEntrance(
    delayMillis: Int = 0,
    slideOffsetPx: Float = 18f,
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 320,
                easing = StudioMotion.ScreenEase
            )
        )
    }
    val value = progress.value
    this.graphicsLayer {
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * slideOffsetPx
        val s = 0.97f + 0.03f * value
        scaleX = s
        scaleY = s
    }
}

/**
 * Transparent interactive icon button with refined tactile scale, optional rotation or press nudge,
 * and optional hairline outline (never adds a filled background behind the icon).
 */
@Composable
fun InteractiveIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = StudioColors.TextPrimary,
    iconSize: Dp = 22.dp,
    buttonSize: Dp = 42.dp,
    outlined: Boolean = false,
    rotateOnClickDegrees: Float = 0f,
    nudgeXOnPressPx: Float = 0f,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var clickRotation by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "interactive_icon_scale"
    )
    val animatedRotation by animateFloatAsState(
        targetValue = clickRotation,
        animationSpec = tween(
            durationMillis = 300,
            easing = StudioMotion.ScreenEase
        ),
        label = "interactive_icon_rotation"
    )
    val animatedNudgeX by animateFloatAsState(
        targetValue = if (isPressed && enabled) nudgeXOnPressPx else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "interactive_icon_nudge"
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .then(
                if (outlined) {
                    Modifier.border(1.dp, StudioColors.Border, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (rotateOnClickDegrees != 0f) {
                        clickRotation += rotateOnClickDegrees
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    rotationZ = animatedRotation
                    translationX = animatedNudgeX
                }
        )
    }
}

/**
 * Outlined three-dot overflow menu button with transparent background, tactile press scale,
 * active border highlight, and smooth 90° rotation when the dropdown menu opens.
 */
@Composable
fun OutlinedThreeDotButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed && enabled -> 0.88f
            expanded -> 1.03f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "three_dot_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(
            durationMillis = 260,
            easing = StudioMotion.ScreenEase
        ),
        label = "three_dot_rotation"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) StudioColors.AccentBlue else StudioColors.Border,
        animationSpec = tween(220),
        label = "three_dot_border"
    )
    val iconTint by animateColorAsState(
        targetValue = if (expanded) StudioColors.AccentBlueSoft else StudioColors.TextPrimary,
        animationSpec = tween(220),
        label = "three_dot_tint"
    )

    Box(
        modifier = modifier
            .size(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = PhosphorIcons.Regular.DotsThreeVertical,
            contentDescription = "Menu",
            tint = if (enabled) iconTint else iconTint.copy(alpha = 0.4f),
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    rotationZ = rotation
                }
        )
    }
}

/**
 * Flat, simple, and clean floating capsule navigation bar with a uniform solid surface
 * and crisp 1.dp border (no drop shadows or gradients).
 */
@Composable
fun FrostedFloatingNavBar(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 6.dp,
    itemSpacing: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(StudioColors.SurfaceElevated)
            .border(width = 1.dp, color = StudioColors.Border, shape = CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Clean flat icon + label-below item inside a [FrostedFloatingNavBar].
 * Transparent at rest; shows a simple flat rounded fill only while pressed or clicked.
 */
@Composable
fun FrostedNavActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 74.dp,
    highlighted: Boolean = false,
    highlightColor: Color? = null,
) {
    val isDark = LocalStudioColors.current.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var clickPulseToken by remember { mutableIntStateOf(0) }
    var isClickFlashing by remember { mutableStateOf(false) }

    LaunchedEffect(clickPulseToken) {
        if (clickPulseToken > 0) {
            isClickFlashing = true
            delay(200L)
            isClickFlashing = false
        }
    }

    val showPillFill = enabled && (isPressed || isClickFlashing)

    val iconScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "frosted_nav_icon_scale"
    )

    val activeFillColor = when {
        highlightColor != null -> highlightColor.copy(alpha = if (isDark) 0.18f else 0.12f)
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val itemBg by animateColorAsState(
        targetValue = if (showPillFill) activeFillColor else Color.Transparent,
        animationSpec = tween(durationMillis = if (showPillFill) 80 else 180),
        label = "frosted_nav_item_bg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .widthIn(min = minWidth)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.94f)
            .clip(CircleShape)
            .background(itemBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    clickPulseToken += 1
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

private val PremiumRevealEase = CubicBezierEasing(0.22f, 0f, 0.12f, 1f)

/**
 * Viewport-lazy thumbnail renderer with a sculpted, slow premium skeleton shimmer placeholder
 * and a silky, organically staggered reveal once the image is decoded.
 * Because LazyVerticalGrid only composes visible tiles, Coil only decodes photos currently on screen.
 */
@Composable
fun SkeletonPhotoThumbnail(
    data: Any?,
    contentDescription: String?,
    thumbnailSizePx: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalStudioColors.current.isDark
    val tilePhaseOffset = remember(data) {
        ((data.hashCode() and 0x7FFFFFFF) % 7) * 0.08f
    }

    var decoded by remember(data) { mutableStateOf(false) }
    var readyToReveal by remember(data) { mutableStateOf(false) }

    LaunchedEffect(data, decoded) {
        if (decoded && !readyToReveal) {
            // Brief organic stagger so newly visible viewport photos glide in smoothly after the shimmer
            val staggerMs = 180L + ((data.hashCode() and 0x7FFFFFFF) % 5) * 35L
            delay(staggerMs)
            readyToReveal = true
        }
    }

    val imageAlpha by animateFloatAsState(
        targetValue = if (readyToReveal) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = PremiumRevealEase),
        label = "skeleton_photo_alpha"
    )
    val imageScale by animateFloatAsState(
        targetValue = if (readyToReveal) 1f else 0.975f,
        animationSpec = tween(durationMillis = 700, easing = PremiumRevealEase),
        label = "skeleton_photo_scale"
    )

    Box(modifier = modifier) {
        if (imageAlpha < 0.995f) {
            PremiumSkeletonShimmer(
                isDark = isDark,
                phaseOffset = tilePhaseOffset,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - imageAlpha).coerceIn(0f, 1f) }
            )
        }

        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(data)
                .size(thumbnailSizePx)
                .crossfade(false)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            onSuccess = { decoded = true },
            onError = { decoded = true },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = imageAlpha
                    scaleX = imageScale
                    scaleY = imageScale
                }
        )
    }
}

@Composable
private fun PremiumSkeletonShimmer(
    isDark: Boolean,
    phaseOffset: Float,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "premium_skeleton_shimmer")
    val rawSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_sweep"
    )
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_breath"
    )

    val sweep = ((rawSweep + phaseOffset) % 1f) * 2.4f - 0.7f

    val baseTop = if (isDark) Color(0xFF13151C) else Color(0xFFE7ECF2)
    val baseBottom = if (isDark) Color(0xFF0E1015) else Color(0xFFF1F4F8)
    val sheenPeak = if (isDark) Color(0xFF2D3344) else Color(0xFFFFFFFF)
    val sheenMid = if (isDark) Color(0xFF1E222E) else Color(0xFFF8FAFC)
    val glyphColor = if (isDark) Color.White.copy(alpha = 0.08f + 0.04f * breath) else Color(0xFF64748B).copy(alpha = 0.14f + 0.06f * breath)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f)

    Canvas(modifier = modifier) {
        // 1. Velvety neutral sculpted base gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseTop, baseBottom)
            )
        )

        // 2. Soft breathing ambient center glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    sheenMid.copy(alpha = 0.55f * breath),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = size.maxDimension * 0.65f
            )
        )

        // 3. Minimalist centered photo silhouette mark
        val frameW = size.width * 0.30f
        val frameH = size.height * 0.24f
        val left = (size.width - frameW) * 0.5f
        val top = (size.height - frameH) * 0.5f
        val strokeW = 1.25.dp.toPx()

        drawRoundRect(
            color = glyphColor,
            topLeft = Offset(left, top),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = glyphColor,
            radius = frameH * 0.11f,
            center = Offset(left + frameW * 0.28f, top + frameH * 0.34f)
        )
        val mountain = Path().apply {
            moveTo(left + frameW * 0.14f, top + frameH * 0.80f)
            lineTo(left + frameW * 0.42f, top + frameH * 0.52f)
            lineTo(left + frameW * 0.60f, top + frameH * 0.68f)
            lineTo(left + frameW * 0.74f, top + frameH * 0.54f)
            lineTo(left + frameW * 0.88f, top + frameH * 0.80f)
        }
        drawPath(
            path = mountain,
            color = glyphColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 4. Slow angled 5-stop silk specular highlight ribbon sweeping diagonally
        val band = size.width * 0.58f
        val startX = size.width * sweep - band
        val endX = size.width * sweep + band
        drawRect(
            brush = Brush.linearGradient(
                0.0f to Color.Transparent,
                0.30f to sheenMid.copy(alpha = 0.25f),
                0.50f to sheenPeak.copy(alpha = if (isDark) 0.58f else 0.75f),
                0.70f to sheenMid.copy(alpha = 0.25f),
                1.0f to Color.Transparent,
                start = Offset(startX, 0f),
                end = Offset(endX, size.height * 0.75f)
            )
        )

        // 5. Crisp subtle inner hairline frame
        drawRect(
            color = rimColor,
            style = Stroke(width = 0.75.dp.toPx())
        )
    }
}

/**
 * Minimal centered empty-state icon and label (no background fill behind icon).
 */
@Composable
fun EmptyStateBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.staggeredPopEntrance(delayMillis = 30, slideOffsetPx = 14f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = StudioColors.TextSecondary.copy(alpha = 0.75f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            color = StudioColors.TextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
