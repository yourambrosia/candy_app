/**
 * ExpressiveCircularProgress.kt
 * 
 * A custom circular progress bar component, primarily used for displaying 
 * daily step goal progress in the Candy app.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import com.hello.candy.ui.IndicatorStyle
import kotlin.math.cos
import kotlin.math.sin

private const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
private const val TWO_PI = (2.0 * Math.PI).toFloat()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCircularProgress(
    progress: () -> Float,
    isWalking: Boolean,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    trackColor: Color = Color.Gray.copy(alpha = 0.3f),
    strokeWidth: Dp = 6.dp,
    amplitude: Dp = 12.dp,
    frequency: Float = 22f,
    resolution: Float = 0.5f,
    indicatorStyle: IndicatorStyle = IndicatorStyle.WAVY_THUMB
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    val waveDuration = if (isWalking) 1200 else 2200
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(
            animation = tween(waveDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseAnimation"
    )

    val animatedAmplitude by animateDpAsState(
        targetValue = if (isPaused) 0.dp else if (isWalking) amplitude * 1.3f else amplitude,
        animationSpec = tween(500),
        label = "amplitudeAnimation"
    )

    // Reusable Paths to eliminate object allocation and GC churn on every animation frame
    val wavePath = remember { Path() }
    val unitFlowerPath = remember {
        val raw = Path()
        Morph(MaterialShapes.Sunny, MaterialShapes.Sunny).toPath(progress = 0f, path = raw)
        val b = raw.getBounds()
        val maxDim = maxOf(b.width, b.height, 0.001f)
        val normMatrix = Matrix().apply {
            scale(1f / maxDim, 1f / maxDim)
        }
        Path().apply {
            addPath(raw)
            transform(normMatrix)
            val c = getBounds().center
            translate(Offset(-c.x, -c.y))
        }
    }

    Canvas(modifier = modifier) {
        val strokeWidthPx = strokeWidth.toPx()
        val tipMargin = (strokeWidthPx * 1.55f).coerceAtLeast(8.dp.toPx())
        val radius = (size.minDimension / 2f - amplitude.toPx() - tipMargin).coerceAtLeast(16.dp.toPx())
        val currentCenter = size.center
        val amplitudePx = animatedAmplitude.toPx()
        val currentProgress = progress().coerceIn(0f, 1f)

        // Draw background track (Material 3 / Pixel style)
        val gapAngle = 6f
        val totalAngle = currentProgress * 360f
        val trackStartAngle = if (currentProgress > 0f) totalAngle + gapAngle - 90f else -90f + gapAngle
        val trackSweepAngle = if (currentProgress > 0f) 360f - totalAngle - 2 * gapAngle else 360f - 2 * gapAngle

        if (trackSweepAngle > 0f) {
            drawArc(
                color = trackColor,
                startAngle = trackStartAngle,
                sweepAngle = trackSweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )
        }

        if (currentProgress > 0f) {
            if (amplitudePx <= 0.5f) {
                // When paused or flat, drawArc is hardware-accelerated and instant
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = totalAngle,
                    useCenter = false,
                    topLeft = Offset(currentCenter.x - radius, currentCenter.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            } else {
                wavePath.rewind()
                val step = resolution.coerceAtLeast(1.0f)
                var currentAngle = 0f
                var lastDrawnAngle = 0f
                while (currentAngle <= totalAngle) {
                    val angleRad = (currentAngle - 90f) * DEG_TO_RAD
                    val shift = sin(angleRad * frequency + phase) * amplitudePx
                    val r = radius + shift
                    val x = currentCenter.x + r * cos(angleRad)
                    val y = currentCenter.y + r * sin(angleRad)

                    if (currentAngle == 0f) {
                        wavePath.moveTo(x, y)
                    } else {
                        wavePath.lineTo(x, y)
                    }
                    lastDrawnAngle = currentAngle
                    currentAngle += step
                }
                if (lastDrawnAngle < totalAngle) {
                    val endRad = (totalAngle - 90f) * DEG_TO_RAD
                    val shift = sin(endRad * frequency + phase) * amplitudePx
                    val r = radius + shift
                    wavePath.lineTo(currentCenter.x + r * cos(endRad), currentCenter.y + r * sin(endRad))
                }

                drawPath(
                    path = wavePath,
                    color = color,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }

            // Draw the leading-edge tip ornament (flower bead or radial capsule)
            if (indicatorStyle != IndicatorStyle.GAP) {
                val endAngleRad = (totalAngle - 90f) * DEG_TO_RAD
                val followsWave = indicatorStyle == IndicatorStyle.WAVY_THUMB || indicatorStyle == IndicatorStyle.FLOWER_THUMB
                val finalThumbR = if (followsWave && amplitudePx > 0.5f) {
                    val endShift = sin(endAngleRad * frequency + phase) * amplitudePx
                    radius + endShift
                } else {
                    radius
                }

                val cosEnd = cos(endAngleRad)
                val sinEnd = sin(endAngleRad)

                if (indicatorStyle == IndicatorStyle.FLOWER_THUMB) {
                    val tipX = currentCenter.x + finalThumbR * cosEnd
                    val tipY = currentCenter.y + finalThumbR * sinEnd
                    val flowerSize = (strokeWidthPx * 2.7f).coerceAtLeast(16.dp.toPx())
                    val spinDeg = (phase / TWO_PI) * 360f + totalAngle
                    withTransform({
                        translate(tipX, tipY)
                        rotate(degrees = spinDeg, pivot = Offset.Zero)
                        scale(scaleX = flowerSize, scaleY = flowerSize, pivot = Offset.Zero)
                    }) {
                        drawPath(path = unitFlowerPath, color = color)
                    }
                } else {
                    val thumbLengthPx = (strokeWidthPx * 2.5f).coerceAtLeast(16.dp.toPx())
                    val startThumbX = currentCenter.x + (finalThumbR - thumbLengthPx / 2f) * cosEnd
                    val startThumbY = currentCenter.y + (finalThumbR - thumbLengthPx / 2f) * sinEnd
                    val endThumbX = currentCenter.x + (finalThumbR + thumbLengthPx / 2f) * cosEnd
                    val endThumbY = currentCenter.y + (finalThumbR + thumbLengthPx / 2f) * sinEnd

                    drawLine(
                        color = color,
                        start = Offset(startThumbX, startThumbY),
                        end = Offset(endThumbX, endThumbY),
                        strokeWidth = strokeWidthPx * 1.45f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
