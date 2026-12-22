package com.retrevni.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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

/**
 * Applies a visible, lively spring press-down and overshoot bounce tied to [interactionSource].
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.92f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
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
 * Smooth entrance rise + spring scale pop when a screen section first enters composition.
 */
fun Modifier.staggeredPopEntrance(
    delayMillis: Int = 0,
    slideOffsetPx: Float = 28f,
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    val value = progress.value
    this.graphicsLayer {
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * slideOffsetPx
        val s = 0.94f + 0.06f * value
        scaleX = s
        scaleY = s
    }
}

/**
 * Interactive icon button with visible spring bounce and optional rotation or directional nudge on tap.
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
        targetValue = if (isPressed && enabled) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "interactive_icon_scale"
    )
    val animatedRotation by animateFloatAsState(
        targetValue = clickRotation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "interactive_icon_rotation"
    )
    val animatedNudgeX by animateFloatAsState(
        targetValue = if (isPressed && enabled) nudgeXOnPressPx else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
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
                    Modifier
                        .background(StudioColors.Surface)
                        .border(1.dp, StudioColors.Border, CircleShape)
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
 * Outlined three-dot overflow menu button with tactile spring bounce, active border highlight,
 * and smooth 90° rotation when the dropdown menu opens.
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
            isPressed && enabled -> 0.85f
            expanded -> 1.05f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "three_dot_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "three_dot_rotation"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) StudioColors.AccentBlue else StudioColors.Border,
        animationSpec = tween(200),
        label = "three_dot_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (expanded) StudioColors.AccentBlue.copy(alpha = 0.14f) else StudioColors.Surface,
        animationSpec = tween(200),
        label = "three_dot_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (expanded) StudioColors.AccentBlueSoft else StudioColors.TextPrimary,
        animationSpec = tween(200),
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
            .background(bgColor)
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
 * Concentric frosted-glass floating capsule navigation bar inspired by translucent liquid glass.
 * Keeps a tight 4.dp rim padding so each item's pressed pill nests cleanly inside the outer border.
 */
@Composable
fun FrostedFloatingNavBar(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 4.dp,
    itemSpacing: Dp = 2.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = LocalStudioColors.current.isDark
    val glassFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF282624).copy(alpha = 0.72f),
                Color(0xFF171615).copy(alpha = 0.80f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.84f),
                Color(0xFFEFF2F7).copy(alpha = 0.76f)
            )
        )
    }
    val glassBorder = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFF94A3B8).copy(alpha = 0.36f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 22.dp else 14.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.18f)
            )
            .clip(CircleShape)
    ) {
        // Frosted haze backdrop layer (blurred softly on API 31+ without affecting text sharpness)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(20.dp, BlurredEdgeTreatment.Rectangle)
                    } else {
                        Modifier
                    }
                )
                .background(glassFill)
        )

        // Subtle glass specular sheen across top edge + luminous rim outline
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (isDark) 0.13f else 0.55f),
                        0.42f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
                .border(width = 1.dp, brush = glassBorder, shape = CircleShape)
        )

        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Interactive icon + label-below item inside a [FrostedFloatingNavBar].
 * Transparent at rest; displays the concentric frosted pill fill ONLY when pressed or clicked.
 */
@Composable
fun FrostedNavActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 76.dp,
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
            delay(240L)
            isClickFlashing = false
        }
    }

    val showPillFill = enabled && (isPressed || isClickFlashing)

    val iconScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "frosted_nav_icon_scale"
    )

    val activeFillColor = when {
        highlightColor != null -> highlightColor.copy(alpha = if (isDark) 0.28f else 0.18f)
        isDark -> Color.White.copy(alpha = 0.22f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    val itemBg by animateColorAsState(
        targetValue = if (showPillFill) activeFillColor else Color.Transparent,
        animationSpec = tween(durationMillis = if (showPillFill) 90 else 220),
        label = "frosted_nav_item_bg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .widthIn(min = minWidth)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.92f)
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
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Viewport-lazy thumbnail renderer with a slow shimmer skeleton placeholder while decoding
 * and a calm, slow fade-in reveal once the image is ready.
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
    var isLoaded by remember(data) { mutableStateOf(false) }

    val imageAlpha by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "skeleton_photo_alpha"
    )
    val imageScale by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0.96f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "skeleton_photo_scale"
    )

    Box(modifier = modifier) {
        if (imageAlpha < 0.99f) {
            SlowSkeletonShimmer(
                isDark = isDark,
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
            onSuccess = { isLoaded = true },
            onError = { isLoaded = true },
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
private fun SlowSkeletonShimmer(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "photo_skeleton_shimmer")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_sweep"
    )

    val baseColor = if (isDark) Color(0xFF14161D) else Color(0xFFE5EAF0)
    val highlightColor = if (isDark) Color(0xFF272C3A) else Color(0xFFF8FAFC)

    Canvas(modifier = modifier) {
        drawRect(color = baseColor)
        val bandWidth = size.width * 0.65f
        val startX = size.width * shimmerProgress - bandWidth
        val endX = size.width * shimmerProgress + bandWidth
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset(startX, 0f),
                end = Offset(endX, size.height)
            )
        )
    }
}
