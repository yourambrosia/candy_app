/**
 * CircularStepWidget.kt
 * 
 * Home screen widget that displays daily step count and goal progress as an elegant circular activity ring.
 */
package com.hello.candy.widget

import android.content.Context
import com.hello.candy.R
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.GlanceTheme
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.hello.candy.MainActivity
import com.hello.candy.data.StepDatabase
import com.hello.candy.data.StepMetrics
import com.hello.candy.data.StepRepository
import kotlinx.coroutines.flow.first
import java.util.Locale

class CircularStepWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cached = WidgetDataCache.getTodayData(context)
        var steps = cached.steps
        var goal = cached.goal

        if (!cached.isInitialized) {
            val database = StepDatabase.getDatabase(context)
            val repository = StepRepository(database.stepDao(), context)
            val todayEntry = repository.getTodayEntry()
            steps = todayEntry.steps
            goal = todayEntry.goal
        }

        val progressRatio = (steps.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)

        val activeColor = getDynamicActiveColor(context)
        val trackColor = getDynamicTrackColor(context)

        val res = WidgetLocaleHelper.localizedContext(context)

        provideContent {
            GlanceTheme {
                CircularStepWidgetContent(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    activeColor = activeColor,
                    trackColor = trackColor,
                    res = res
                )
            }
        }
    }
}

@Composable
private fun CircularStepWidgetContent(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    activeColor: Int,
    trackColor: Int,
    res: android.content.Context
) {
    val size = LocalSize.current
    val width = size.width
    val height = size.height

    val isCompactHeight = height < 105.dp
    val isNarrow = width < 115.dp
    val isUltraCompact = isNarrow && isCompactHeight
    val isWide = width >= 230.dp
    val isTall = height >= 260.dp

    val cardPadding = if (isUltraCompact || isNarrow) 8.dp else if (isCompactHeight) 10.dp else 14.dp
    val cardRadius = if (isUltraCompact) 18.dp else if (isTall) 28.dp else 24.dp
    val (heightCm, weightKg) = StepMetrics.getFastHeightAndWeight(res.applicationContext ?: res)
    val distanceKm = StepMetrics.stepsToKm(steps, heightCm).toFloat()
    val caloriesKcal = StepMetrics.stepsToKcal(steps, heightCm, weightKg).toInt()

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(cardRadius)
            .padding(cardPadding),
        contentAlignment = Alignment.Center
    ) {
        when {
            // 1x1 Ultra Compact Ring
            isUltraCompact -> {
                CircularDial(
                    steps = steps,
                    progressRatio = progressRatio,
                    activeColor = activeColor,
                    trackColor = trackColor,
                    dialSizeDp = 64.dp,
                    strokeWidthPx = 18f,
                    showPercentage = false
                )
            }
            // 2x1 / 3x1 / 4x1 Horizontal Banner
            isCompactHeight -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularDial(
                        steps = steps,
                        progressRatio = progressRatio,
                        activeColor = activeColor,
                        trackColor = trackColor,
                        dialSizeDp = 60.dp,
                        strokeWidthPx = 16f,
                        showPercentage = true,
                        showStepsInDial = false
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$steps",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = res.getString(R.string.out_of_goal, goal),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
            // 3x2, 4x2 Wide Layout
            isWide && !isTall -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularDial(
                        steps = steps,
                        progressRatio = progressRatio,
                        activeColor = activeColor,
                        trackColor = trackColor,
                        dialSizeDp = if (height > 150.dp) 110.dp else 84.dp,
                        strokeWidthPx = if (height > 150.dp) 24f else 20f,
                        showPercentage = true
                    )
                    Spacer(modifier = GlanceModifier.width(16.dp))
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = res.getString(R.string.steps_count, steps),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = res.getString(R.string.out_of_goal, goal),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .background(GlanceTheme.colors.surfaceVariant)
                                    .cornerRadius(10.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = WidgetLocaleHelper.formatDistance(res, distanceKm, false),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .background(GlanceTheme.colors.surfaceVariant)
                                    .cornerRadius(10.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = res.getString(R.string.kcal_value, caloriesKcal),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
            // Standard 2x2, 2x3, Tall Layout
            else -> {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dialSize = when {
                        height >= 260.dp -> 150.dp
                        height >= 180.dp -> 120.dp
                        else -> 88.dp
                    }
                    val stroke = when {
                        height >= 260.dp -> 30f
                        height >= 180.dp -> 26f
                        else -> 20f
                    }

                    CircularDial(
                        steps = steps,
                        progressRatio = progressRatio,
                        activeColor = activeColor,
                        trackColor = trackColor,
                        dialSizeDp = dialSize,
                        strokeWidthPx = stroke,
                        showPercentage = true
                    )

                    if (height >= 180.dp) {
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        Text(
                            text = res.getString(R.string.out_of_goal_steps, goal),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    if (isTall) {
                        Spacer(modifier = GlanceModifier.height(12.dp))
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .background(GlanceTheme.colors.surfaceVariant)
                                    .cornerRadius(12.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = WidgetLocaleHelper.formatDistance(res, distanceKm, true),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(8.dp))
                            Box(
                                modifier = GlanceModifier
                                    .background(GlanceTheme.colors.surfaceVariant)
                                    .cornerRadius(12.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = res.getString(R.string.kcal_value, caloriesKcal),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularDial(
    steps: Int,
    progressRatio: Float,
    activeColor: Int,
    trackColor: Int,
    dialSizeDp: Dp,
    strokeWidthPx: Float,
    showPercentage: Boolean = true,
    showStepsInDial: Boolean = true
) {
    val isGoalReached = progressRatio >= 0.999f
    val drawCheckmarkInCenter = isGoalReached && !showStepsInDial

    val bitmap = createCircleProgressBitmap(
        sizePx = 200,
        strokeWidthPx = strokeWidthPx,
        progressRatio = progressRatio,
        trackColor = trackColor,
        progressColor = activeColor,
        drawCheckmark = drawCheckmarkInCenter
    )

    Box(
        modifier = GlanceModifier.size(dialSizeDp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = if (isGoalReached) "Goal achieved" else "Progress Ring",
            modifier = GlanceModifier.fillMaxSize()
        )
        if (showStepsInDial) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (steps >= 10000) String.format(Locale.US, "%.1fk", steps / 1000f) else "$steps",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = if (dialSizeDp > 80.dp) 18.sp else 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (showPercentage) {
                    Text(
                        text = if (isGoalReached) "✓" else "${(progressRatio * 100).toInt()}%",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = if (dialSizeDp > 80.dp) 11.sp else 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        } else if (showPercentage && !isGoalReached) {
            Text(
                text = "${(progressRatio * 100).toInt()}%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

private fun createCircleProgressBitmap(
    sizePx: Int,
    strokeWidthPx: Float,
    progressRatio: Float,
    trackColor: Int,
    progressColor: Int,
    drawCheckmark: Boolean = false
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val halfStroke = strokeWidthPx / 2f
    val rect = RectF(halfStroke, halfStroke, sizePx - halfStroke, sizePx - halfStroke)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = strokeWidthPx
    }

    // Draw background track ring
    paint.color = trackColor
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, (sizePx - strokeWidthPx) / 2f, paint)

    // Draw progress arc
    if (progressRatio > 0.005f) {
        paint.color = progressColor
        val sweepAngle = (progressRatio.coerceIn(0f, 1f) * 360f)
        canvas.drawArc(rect, -90f, sweepAngle, false, paint)
    }

    // Draw checkmark in center when goal reached and requested
    if (drawCheckmark) {
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokeWidthPx * 0.52f
            color = progressColor
        }
        val checkPath = Path().apply {
            moveTo(sizePx * 0.375f, sizePx * 0.500f)
            lineTo(sizePx * 0.460f, sizePx * 0.585f)
            lineTo(sizePx * 0.655f, sizePx * 0.390f)
        }
        canvas.drawPath(checkPath, checkPaint)
    }

    return bitmap
}

private fun getDynamicActiveColor(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (isDark) {
            ContextCompat.getColor(context, android.R.color.system_accent1_200)
        } else {
            ContextCompat.getColor(context, android.R.color.system_accent1_600)
        }
    } else {
        0xFF80D484.toInt()
    }
}

private fun getDynamicTrackColor(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (isDark) {
            ContextCompat.getColor(context, android.R.color.system_neutral2_700)
        } else {
            ContextCompat.getColor(context, android.R.color.system_neutral2_100)
        }
    } else {
        0xFF344A36.toInt()
    }
}
