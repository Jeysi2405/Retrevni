package com.retrevni.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThreeVertical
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
