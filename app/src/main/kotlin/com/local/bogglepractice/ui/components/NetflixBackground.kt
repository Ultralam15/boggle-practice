package com.local.bogglepractice.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.local.bogglepractice.ui.theme.NetflixColors

/**
 * Full-screen Netflix Boggle Party default sky-blue-to-periwinkle vertical gradient
 * with faint + / × / mini-tile geometric texture and animated diagonal warning stripes
 * around the screen perimeter during the final 10 seconds and at 0:00.
 */
@Composable
fun NetflixBackground(
    modifier: Modifier = Modifier,
    showTimeUpStripes: Boolean = false,
    lowTimeIntensity: Float = 0f, // 0f = off, climbs 0f -> 1f across final 10 seconds
    content: @Composable BoxScope.() -> Unit,
) {
    val activeStripes = showTimeUpStripes || lowTimeIntensity > 0f
    val stripePhase = if (activeStripes) {
        val transition = rememberInfiniteTransition(label = "edgeStripes")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (showTimeUpStripes) 450 else 850,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "stripeOffset",
        )
        phase
    } else {
        0f
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to NetflixColors.SkyTop,
                    0.30f to NetflixColors.SkyUpperMid,
                    0.50f to NetflixColors.SkyMid,
                    0.70f to NetflixColors.SkyLowerMid,
                    1.00f to NetflixColors.SkyBottom,
                )
            )

            // Faint geometric +, ×, and die-outline texture
            val markColor = Color.White.copy(alpha = 0.085f)
            val strokeW = 3.dp.toPx()
            val stepX = size.width / 5.2f
            val stepY = size.height / 10.5f
            var row = 0
            var y = stepY * 0.45f
            while (y < size.height) {
                var col = 0
                var x = if (row % 2 == 0) stepX * 0.45f else stepX * 0.95f
                while (x < size.width) {
                    val r = 7.dp.toPx()
                    when ((row * 3 + col) % 4) {
                        0 -> {
                            drawLine(markColor, Offset(x - r, y), Offset(x + r, y), strokeW, StrokeCap.Round)
                            drawLine(markColor, Offset(x, y - r), Offset(x, y + r), strokeW, StrokeCap.Round)
                        }
                        1 -> {
                            val d = r * 0.78f
                            drawLine(markColor, Offset(x - d, y - d), Offset(x + d, y + d), strokeW, StrokeCap.Round)
                            drawLine(markColor, Offset(x + d, y - d), Offset(x - d, y + d), strokeW, StrokeCap.Round)
                        }
                        2 -> {
                            rotate(degrees = 14f, pivot = Offset(x, y)) {
                                drawRoundRect(
                                    color = markColor,
                                    topLeft = Offset(x - r * 1.15f, y - r * 1.15f),
                                    size = Size(r * 2.3f, r * 2.3f),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                        else -> {
                            drawCircle(color = markColor, radius = 3.dp.toPx(), center = Offset(x, y))
                        }
                    }
                    x += stepX
                    col++
                }
                y += stepY
                row++
            }

            if (activeStripes) {
                val intensity = if (showTimeUpStripes) 1f else lowTimeIntensity.coerceIn(0f, 1f)
                val border = (7f + 5f * intensity).dp.toPx()
                val stripeW = 16.dp.toPx()
                val period = stripeW * 2.2f
                val offset = stripePhase * period

                // Shifts from bright cyan-periwinkle at 10s toward urgent cyan-magenta in final seconds / 0:00
                val stripeColorA = lerp(NetflixColors.StripeCyan, NetflixColors.MinBadgeMagenta, (intensity - 0.55f).coerceIn(0f, 1f) * 1.8f)
                    .copy(alpha = 0.42f + 0.46f * intensity)
                val stripeColorB = NetflixColors.StripeBlue.copy(alpha = 0.30f + 0.35f * intensity)

                val framePath = Path().apply {
                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, border))
                    addRect(androidx.compose.ui.geometry.Rect(0f, size.height - border, size.width, size.height))
                    addRect(androidx.compose.ui.geometry.Rect(0f, border, border, size.height - border))
                    addRect(androidx.compose.ui.geometry.Rect(size.width - border, border, size.width, size.height - border))
                }

                clipPath(framePath) {
                    drawRect(color = stripeColorB)
                    val path = Path()
                    var sx = -size.height + offset - period
                    while (sx < size.width + size.height + period) {
                        path.reset()
                        path.moveTo(sx, 0f)
                        path.lineTo(sx + stripeW, 0f)
                        path.lineTo(sx + stripeW - size.height * 0.45f, size.height)
                        path.lineTo(sx - size.height * 0.45f, size.height)
                        path.close()
                        drawPath(path, stripeColorA)
                        sx += period
                    }
                }
            }
        }
        content()
    }
}
