/**
 * StepWidget.kt
 * 
 * Home screen widget that adapts to any launcher grid size (1x1, 2x1, 2x2, 3x2, 4x1, 4x2, 3x3, 4x4, etc.)
 * and provides a responsive view of the user's daily steps and activity progress.
 */
package com.hello.candy.widget

import android.content.Context
import com.hello.candy.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

class StepWidget : GlanceAppWidget() {

    // SizeMode.Exact delivers the exact widget dimensions when resized across any grid size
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
        val res = WidgetLocaleHelper.localizedContext(context)

        provideContent {
            GlanceTheme {
                StepWidgetContent(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    res = res
                )
            }
        }
    }
}

@Composable
private fun StepWidgetContent(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    res: android.content.Context
) {
    val size = LocalSize.current
    val width = size.width
    val height = size.height

    val isCompactHeight = height < 105.dp
    val isNarrow = width < 115.dp
    val isUltraCompact = isNarrow && isCompactHeight
    val isTall = height >= 260.dp // Height > 3 rows (e.g. 3x4, 4x4)

    val cardPadding = if (isUltraCompact || isNarrow) 10.dp else if (isCompactHeight) 12.dp else 16.dp
    val cardRadius = if (isUltraCompact) 18.dp else if (isTall) 28.dp else 24.dp
    val contentWidth = (width - (cardPadding * 2)).coerceAtLeast(20.dp)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(cardRadius)
            .padding(cardPadding)
    ) {
        when {
            // 1x1 Ultra Compact (< 115dp x < 105dp)
            isUltraCompact -> {
                UltraCompactLayout(
                    steps = steps,
                    progressRatio = progressRatio,
                    contentWidth = contentWidth
                )
            }
            // 2x1 / 3x1 / 4x1 / 5x1 Horizontal Banner (< 105dp height)
            isCompactHeight -> {
                HorizontalBannerLayout(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    contentWidth = contentWidth,
                    res = res
                )
            }
            // 1x2 / 1x3 / 1x4 Narrow Vertical (< 115dp width)
            isNarrow -> {
                NarrowVerticalLayout(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    contentWidth = contentWidth,
                    res = res
                )
            }
            // Tall Layout with stats metrics (> 3 rows tall: height >= 260dp, e.g. 3x4, 4x4)
            isTall -> {
                LargeTallLayout(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    contentWidth = contentWidth,
                    width = width,
                    res = res
                )
            }
            // Standard 2x2, 2x3, 2x4, 3x2, 4x2, 3x3, 4x3 Grid (steps + out of goal + percentage)
            else -> {
                StandardSquareLayout(
                    steps = steps,
                    goal = goal,
                    progressRatio = progressRatio,
                    contentWidth = contentWidth,
                    res = res
                )
            }
        }
    }
}

/**
 * 1x1 Ultra Compact Layout: Progress Bar + Steps Count only (no /XXXX)
 */
@Composable
private fun UltraCompactLayout(
    steps: Int,
    progressRatio: Float,
    contentWidth: Dp
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start,
        verticalAlignment = Alignment.Top
    ) {
        StepProgressBar(
            progressRatio = progressRatio,
            availableWidth = contentWidth,
            barHeight = 14.dp,
            barCornerRadius = 7.dp,
            innerPadding = 2.dp
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = if (steps >= 10000) String.format(Locale.US, "%.1fk", steps / 1000f) else "$steps",
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

/**
 * 2x1, 3x1, 4x1 Horizontal Banner Layout: "3760 out of 6000" + Progress Bar
 */
@Composable
private fun HorizontalBannerLayout(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    contentWidth: Dp,
    res: android.content.Context
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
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
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = res.getString(R.string.out_of_goal, goal),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        StepProgressBar(
            progressRatio = progressRatio,
            availableWidth = contentWidth,
            barHeight = 16.dp,
            barCornerRadius = 8.dp,
            innerPadding = 2.dp
        )
    }
}

/**
 * 1x2, 1x3, 1x4 Narrow Vertical Layout
 */
@Composable
private fun NarrowVerticalLayout(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    contentWidth: Dp,
    res: android.content.Context
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start
    ) {
        StepProgressBar(
            progressRatio = progressRatio,
            availableWidth = contentWidth,
            barHeight = 18.dp,
            barCornerRadius = 9.dp,
            innerPadding = 2.dp
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = if (steps >= 10000) String.format(Locale.US, "%.1fk", steps / 1000f) else "$steps",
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
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = "${(progressRatio * 100).toInt()}%",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

/**
 * Standard 2x2, 2x3, 2x4, 3x2, 4x2, 3x3, 4x3 Layout:
 * Top: Progress bar
 * Upper: "XXXX steps" \n "out of XXXX" \n "XX%"
 */
@Composable
private fun StandardSquareLayout(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    contentWidth: Dp,
    res: android.content.Context
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start
    ) {
        StepProgressBar(
            progressRatio = progressRatio,
            availableWidth = contentWidth,
            barHeight = 26.dp,
            barCornerRadius = 13.dp,
            innerPadding = 3.dp
        )
        Spacer(modifier = GlanceModifier.height(14.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = res.getString(R.string.steps_count, steps),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = res.getString(R.string.out_of_goal, goal),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = "${(progressRatio * 100).toInt()}%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
    }
}

/**
 * 3x4, 4x4 Large Tall Layout (> 3 rows tall: height >= 260dp)
 */
@Composable
private fun LargeTallLayout(
    steps: Int,
    goal: Int,
    progressRatio: Float,
    contentWidth: Dp,
    width: Dp,
    res: android.content.Context
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Start
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = res.getString(R.string.today_steps_label),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.surfaceVariant)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${(progressRatio * 100).toInt()}%",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        StepProgressBar(
            progressRatio = progressRatio,
            availableWidth = contentWidth,
            barHeight = 28.dp,
            barCornerRadius = 14.dp,
            innerPadding = 3.dp
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Large step count
        Text(
            text = "$steps",
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = res.getString(R.string.out_of_goal, goal),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Bottom Stats Row (Distance, Calories, Active)
        val (heightCm, weightKg) = StepMetrics.getFastHeightAndWeight(res.applicationContext ?: res)
        val distanceKm = StepMetrics.stepsToKm(steps, heightCm).toFloat()
        val caloriesKcal = StepMetrics.stepsToKcal(steps, heightCm, weightKg).toInt()
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetStatCard(
                label = res.getString(R.string.distance_label),
                value = WidgetLocaleHelper.formatDistance(res, distanceKm, true),
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetStatCard(
                label = res.getString(R.string.calories_label),
                value = res.getString(R.string.kcal_value, caloriesKcal),
                modifier = GlanceModifier.defaultWeight()
            )
            if (width >= 240.dp) {
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetStatCard(
                    label = res.getString(R.string.active_label),
                    value = res.getString(R.string.min_value, (steps / 100).coerceAtLeast(1)),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

/**
 * Adaptive Progress Bar Pill that seamlessly adapts to any width
 */
@Composable
private fun StepProgressBar(
    progressRatio: Float,
    availableWidth: Dp,
    barHeight: Dp = 26.dp,
    barCornerRadius: Dp = 13.dp,
    innerPadding: Dp = 3.dp,
    modifier: GlanceModifier = GlanceModifier
) {
    val trackInnerWidth = (availableWidth - (innerPadding * 2)).coerceAtLeast(4.dp)
    val activePillWidth = (trackInnerWidth * progressRatio).coerceIn(
        if (progressRatio > 0.005f) 8.dp else 0.dp,
        trackInnerWidth
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(barCornerRadius)
            .padding(innerPadding)
    ) {
        if (progressRatio > 0f) {
            Box(
                modifier = GlanceModifier
                    .width(activePillWidth)
                    .fillMaxHeight()
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius((barCornerRadius - innerPadding).coerceAtLeast(2.dp))
            ) {}
        }
    }
}

@Composable
private fun WidgetStatCard(
    label: String,
    value: String,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .padding(8.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = label,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = value,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}



