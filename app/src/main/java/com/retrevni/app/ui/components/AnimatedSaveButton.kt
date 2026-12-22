package com.retrevni.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrevni.app.ui.theme.StudioColors

private enum class SaveVisualPhase {
    DISABLED,
    READY,
    SAVING,
    SAVED,
}

/**
 * Tactile animated Save button featuring:
 * - Spring press feedback
 * - Animated rotating iridescent halo border while saving
 * - Elastic pop + animated stroke-drawn checkmark + radial shimmer burst upon save completion
 */
@Composable
fun AnimatedSaveButton(
    label: String,
    enabled: Boolean,
    isSaving: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val phase = when {
        isSaving -> SaveVisualPhase.SAVING
        isSaved && enabled -> SaveVisualPhase.SAVED
        enabled -> SaveVisualPhase.READY
        else -> SaveVisualPhase.DISABLED
    }

    // Spring scale for press bounce and save-complete celebration pop
    val celebrationScale = remember { Animatable(1f) }
    val checkDrawProgress = remember { Animatable(if (isSaved) 1f else 0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(isSaved) {
        if (isSaved) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            checkDrawProgress.snapTo(0f)
            burstProgress.snapTo(0f)
            celebrationScale.animateTo(
                targetValue = 1.07f,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
            )
            celebrationScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            checkDrawProgress.snapTo(0f)
            burstProgress.snapTo(0f)
        }
    }

    LaunchedEffect(isSaved) {
        if (isSaved) {
            checkDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(isSaved) {
        if (isSaved) {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "save_button_glow")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "save_border_sweep"
    )
    val readyPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "save_ready_pulse"
    )

    val containerColor by animateColorAsState(
        targetValue = when (phase) {
            SaveVisualPhase.SAVED -> StudioColors.AccentMint
            SaveVisualPhase.SAVING -> StudioColors.AccentMint.copy(alpha = 0.18f)
            SaveVisualPhase.READY -> StudioColors.AccentMint.copy(alpha = 0.14f)
            SaveVisualPhase.DISABLED -> StudioColors.Surface
        },
        animationSpec = tween(durationMillis = 320),
        label = "save_container_color"
    )

    val contentColor by animateColorAsState(
        targetValue = when (phase) {
            SaveVisualPhase.SAVED -> StudioColors.Background
            SaveVisualPhase.SAVING, SaveVisualPhase.READY -> StudioColors.AccentMint
            SaveVisualPhase.DISABLED -> StudioColors.TextSecondary.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 280),
        label = "save_content_color"
    )

    val pressScale = if (isPressed && enabled && !isSaving) 0.95f else 1f
    val totalScale = celebrationScale.value * pressScale
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
            }
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !isSaving,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Animated border & completion burst overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cornerPx = 16.dp.toPx()
            val strokePx = if (phase == SaveVisualPhase.SAVING) 2.dp.toPx() else 1.2.dp.toPx()

            when (phase) {
                SaveVisualPhase.SAVING -> {
                    rotate(degrees = sweepAngle) {
                        drawRoundRect(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF4285F4),
                                    StudioColors.AccentMint,
                                    Color(0xFF8B5CF6),
                                    Color.White,
                                    Color(0xFF4285F4),
                                )
                            ),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
                SaveVisualPhase.READY -> {
                    drawRoundRect(
                        color = StudioColors.AccentMint.copy(alpha = readyPulse),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx)
                    )
                }
                SaveVisualPhase.SAVED -> {
                    // Expanding shimmer sweep upon completion
                    val b = burstProgress.value
                    if (b in 0.01f..0.99f) {
                        val fade = (1f - b).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f * fade),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.width * (0.25f + 0.65f * b)
                            ),
                            radius = size.width * (0.25f + 0.65f * b),
                            center = Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                    }
                }
                SaveVisualPhase.DISABLED -> {
                    drawRoundRect(
                        color = StudioColors.Border,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(160)))
            },
            label = "save_button_content"
        ) { currentPhase ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                when (currentPhase) {
                    SaveVisualPhase.SAVING -> {
                        CircularProgressIndicator(
                            color = StudioColors.AccentMint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Saving",
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    SaveVisualPhase.SAVED -> {
                        AnimatedCheckmarkIcon(
                            progress = checkDrawProgress.value,
                            color = contentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Saved",
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    SaveVisualPhase.READY, SaveVisualPhase.DISABLED -> {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = label,
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedCheckmarkIcon(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val fullPath = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.78f)
            lineTo(size.width * 0.86f, size.height * 0.24f)
        }
        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val animatedPath = Path()
        measure.getSegment(0f, measure.length * progress.coerceIn(0f, 1f), animatedPath, true)
        drawPath(
            path = animatedPath,
            color = color,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
