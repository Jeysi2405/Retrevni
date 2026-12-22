package com.retrevni.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Centered animated checkmark celebration displayed in the middle of the screen
 * whenever a photo (or batch) finishes saving.
 */
@Composable
fun CenterSaveCheckOverlay(
    triggerToken: Long,
    modifier: Modifier = Modifier,
) {
    if (triggerToken <= 0L) return

    val haptic = LocalHapticFeedback.current
    var visible by remember { mutableStateOf(false) }

    val cardScale = remember { Animatable(0.7f) }
    val cardAlpha = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(triggerToken) {
        visible = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        cardScale.snapTo(0.68f)
        cardAlpha.snapTo(0f)
        checkProgress.snapTo(0f)
        ringProgress.snapTo(0f)

        val enterScale = launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        val enterAlpha = launch {
            cardAlpha.animateTo(1f, animationSpec = tween(180))
        }
        val drawCheck = launch {
            delay(90L)
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        val expandRing = launch {
            delay(80L)
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }

        enterScale.join()
        enterAlpha.join()
        drawCheck.join()
        expandRing.join()

        delay(520L)

        val exitAlpha = launch { cardAlpha.animateTo(0f, animationSpec = tween(260)) }
        val exitScale = launch { cardScale.animateTo(0.9f, animationSpec = tween(260)) }
        exitAlpha.join()
        exitScale.join()

        visible = false
    }

    if (!visible) return

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                    alpha = cardAlpha.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(StudioColors.Surface.copy(alpha = 0.94f))
                .border(1.dp, StudioColors.AccentMint.copy(alpha = 0.45f), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = this.center
                        val baseRadius = size.minDimension * 0.42f

                        // Expanding pulse halo ring
                        val rp = ringProgress.value
                        if (rp in 0.01f..0.99f) {
                            drawCircle(
                                color = StudioColors.AccentMint.copy(alpha = (1f - rp) * 0.55f),
                                radius = baseRadius * (1f + 0.55f * rp),
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        // Inner circle fill & border
                        drawCircle(
                            color = StudioColors.AccentMint.copy(alpha = 0.16f),
                            radius = baseRadius,
                            center = center
                        )
                        drawCircle(
                            color = StudioColors.AccentMint,
                            radius = baseRadius,
                            center = center,
                            style = Stroke(width = 2.2.dp.toPx())
                        )

                        // Animated stroke-drawn checkmark
                        val fullCheck = Path().apply {
                            moveTo(size.width * 0.30f, size.height * 0.52f)
                            lineTo(size.width * 0.45f, size.height * 0.67f)
                            lineTo(size.width * 0.72f, size.height * 0.36f)
                        }
                        val measure = PathMeasure().apply { setPath(fullCheck, false) }
                        val drawn = Path()
                        measure.getSegment(
                            0f,
                            measure.length * checkProgress.value.coerceIn(0f, 1f),
                            drawn,
                            true
                        )
                        drawPath(
                            path = drawn,
                            color = Color.White,
                            style = Stroke(
                                width = 3.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Saved",
                    color = StudioColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
