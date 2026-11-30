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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hello.candy.ui.IndicatorStyle
import kotlin.math.cos
import kotlin.math.sin

private const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
private const val TWO_PI = (2.0 * Math.PI).toFloat()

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

    // Reusable Path to eliminate object allocation and GC churn on every animation frame
    val wavePath = remember { Path() }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2 - strokeWidth.toPx() / 2 - amplitude.toPx()
        val currentCenter = size.center
        val strokeWidthPx = strokeWidth.toPx()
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
                    currentAngle += step
                }

                drawPath(
                    path = wavePath,
                    color = color,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }

            // Draw the "thumb" capsule at the end
            if (indicatorStyle != IndicatorStyle.GAP) {
                val endAngleRad = (totalAngle - 90f) * DEG_TO_RAD
                
                // Radius for the thumb: wavy or static
                val finalThumbR = if (indicatorStyle == IndicatorStyle.WAVY_THUMB && amplitudePx > 0.5f) {
                    val endShift = sin(endAngleRad * frequency + phase) * amplitudePx
                    radius + endShift
                } else {
                    radius
                }
                
                val thumbLengthPx = 16.dp.toPx()
                val cosEnd = cos(endAngleRad)
                val sinEnd = sin(endAngleRad)
                val startThumbX = currentCenter.x + (finalThumbR - thumbLengthPx / 2) * cosEnd
                val startThumbY = currentCenter.y + (finalThumbR - thumbLengthPx / 2) * sinEnd
                val endThumbX = currentCenter.x + (finalThumbR + thumbLengthPx / 2) * cosEnd
                val endThumbY = currentCenter.y + (finalThumbR + thumbLengthPx / 2) * sinEnd

                drawLine(
                    color = color,
                    start = Offset(startThumbX, startThumbY),
                    end = Offset(endThumbX, endThumbY),
                    strokeWidth = strokeWidthPx * 1.5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
