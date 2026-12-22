package com.retrevni.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.retrevni.app.ui.theme.StudioColors

/**
 * Simple black-and-white mirroring emblem matching the Retrevni launcher icon.
 */
@Composable
fun RetrevniLogo(
    size: Dp = 36.dp,
    withTileFrame: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (withTileFrame) {
                    Modifier
                        .clip(shape)
                        .background(Color.Black)
                        .border(1.dp, StudioColors.Border, shape)
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val stroke = (w * 0.055f).coerceAtLeast(2f)

            // Left solid white wing
            val leftPath = Path().apply {
                moveTo(w * 0.415f, h * 0.27f)
                lineTo(w * 0.19f, cy)
                lineTo(w * 0.415f, h * 0.73f)
                close()
            }
            drawPath(leftPath, color = Color.White)

            // Center vertical mirror axis
            drawLine(
                color = Color.White,
                start = Offset(cx, h * 0.20f),
                end = Offset(cx, h * 0.80f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )

            // Right outlined white mirrored wing
            val rightPath = Path().apply {
                moveTo(w * 0.585f, h * 0.295f)
                lineTo(w * 0.79f, cy)
                lineTo(w * 0.585f, h * 0.705f)
                close()
            }
            drawPath(
                path = rightPath,
                color = Color.White,
                style = Stroke(width = stroke, join = StrokeJoin.Round)
            )
        }
    }
}
