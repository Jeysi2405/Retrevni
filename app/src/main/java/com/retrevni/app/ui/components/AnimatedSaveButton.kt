package com.retrevni.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.launch

private val PremiumEase = CubicBezierEasing(0.20f, 0.0f, 0.0f, 1.0f)

private enum class SaveVisualPhase {
    DISABLED,
    READY,
    SAVING,
    SAVED,
}

/**
 * Refined, fast, self-contained animated Save pill button:
 * - Precision tactile press scale (0.97x)
 * - Liquid silver sheen gliding across the pill while saving
 * - Subtle spring micro-pop, precision stroke-drawn checkmark, and single light-sweep on Saved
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

    val confirmScale = remember { Animatable(1f) }
    val checkProgress = remember { Animatable(if (isSaved) 1f else 0f) }
    val finishSweep = remember { Animatable(0f) }

    LaunchedEffect(isSaved) {
        if (isSaved) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            checkProgress.snapTo(0f)
            finishSweep.snapTo(0f)

            val popJob = launch {
                confirmScale.animateTo(1.035f, tween(90, easing = PremiumEase))
                confirmScale.animateTo(
                    1f,
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            val checkJob = launch {
                checkProgress.animateTo(1f, tween(280, easing = PremiumEase))
            }
            val sweepJob = launch {
                finishSweep.animateTo(1f, tween(420, easing = PremiumEase))
            }
            popJob.join()
            checkJob.join()
            sweepJob.join()
        } else {
            checkProgress.snapTo(0f)
            finishSweep.snapTo(0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "save_pill_sheen")
    val savingSheen by infiniteTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saving_sheen_pos"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isSaving) 0.97f else 1f,
        animationSpec = tween(durationMillis = 90, easing = PremiumEase),
        label = "save_press_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = when (phase) {
            SaveVisualPhase.SAVED -> StudioColors.AccentMint
            SaveVisualPhase.SAVING -> StudioColors.SurfaceElevated
            SaveVisualPhase.READY -> StudioColors.AccentWhite
            SaveVisualPhase.DISABLED -> StudioColors.Surface
        },
        animationSpec = tween(durationMillis = 200, easing = PremiumEase),
        label = "save_container_color"
    )

    val contentColor by animateColorAsState(
        targetValue = when (phase) {
            SaveVisualPhase.SAVED -> StudioColors.Background
            SaveVisualPhase.SAVING -> StudioColors.TextPrimary
            SaveVisualPhase.READY -> StudioColors.Background
            SaveVisualPhase.DISABLED -> StudioColors.TextSecondary.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 180, easing = PremiumEase),
        label = "save_content_color"
    )

    val borderColor by animateColorAsState(
        targetValue = when (phase) {
            SaveVisualPhase.SAVED -> StudioColors.AccentMint
            SaveVisualPhase.SAVING -> StudioColors.AccentWhite.copy(alpha = 0.28f)
            SaveVisualPhase.READY -> StudioColors.AccentWhite
            SaveVisualPhase.DISABLED -> StudioColors.Border
        },
        animationSpec = tween(durationMillis = 200, easing = PremiumEase),
        label = "save_border_color"
    )

    val totalScale = confirmScale.value * pressScale

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
            }
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !isSaving,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Restrained liquid light sweep inside the pill during Saving & right after Saved
        if (phase == SaveVisualPhase.SAVING || (phase == SaveVisualPhase.SAVED && finishSweep.value in 0.01f..0.99f)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sweepPos = if (phase == SaveVisualPhase.SAVING) {
                    savingSheen
                } else {
                    -0.35f + finishSweep.value * 1.7f
                }
                val startX = size.width * (sweepPos - 0.30f)
                val endX = size.width * (sweepPos + 0.30f)
                val highlightAlpha = if (phase == SaveVisualPhase.SAVING) 0.14f else 0.36f * (1f - finishSweep.value)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = highlightAlpha),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(endX, size.height)
                    )
                )
            }
        }

        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn(tween(140, easing = PremiumEase)) + scaleIn(initialScale = 0.92f, animationSpec = tween(160, easing = PremiumEase)))
                    .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120)))
            },
            label = "save_pill_content"
        ) { currentPhase ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                when (currentPhase) {
                    SaveVisualPhase.SAVING -> {
                        CircularProgressIndicator(
                            color = StudioColors.AccentWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Saving",
                            color = contentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    SaveVisualPhase.SAVED -> {
                        AnimatedCheckmarkIcon(
                            progress = checkProgress.value,
                            color = contentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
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
                        Spacer(modifier = Modifier.width(8.dp))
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
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
