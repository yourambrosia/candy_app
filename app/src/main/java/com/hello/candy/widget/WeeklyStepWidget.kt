/**
 * WeeklyStepWidget.kt
 * 
 * Modern 7-day activity history widget with goal achievement tracking,
 * active day highlight, and weekly performance metrics chips.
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
import com.hello.candy.data.StepRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayData(
    val dayLabel: String,
    val steps: Int,
    val goal: Int,
    val isToday: Boolean,
    val isGoalMet: Boolean = steps >= goal
)

class WeeklyStepWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cachedWeekly = WidgetDataCache.getWeeklyData(context)
        val res = WidgetLocaleHelper.localizedContext(context)
        val todayDataFast = WidgetDataCache.getTodayData(context)

        val last7Days = if (!cachedWeekly.isNullOrEmpty()) {
            cachedWeekly
        } else {
            val database = StepDatabase.getDatabase(context)
            val repository = StepRepository(database.stepDao(), context)
            val history = repository.getStepHistory().first()
            val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val today = LocalDate.now()
            val dayLetters = WidgetLocaleHelper.getDayOfWeekNarrowLetters(context)

            val computedDays = (6 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                val dateStr = date.format(dateFormatter)
                val entry = history.find { it.date == dateStr }
                val dayLetter = dayLetters[date.dayOfWeek.value - 1]
                val steps = entry?.steps ?: 0
                val goal = entry?.goal ?: 6000
                DayData(
                    dayLabel = dayLetter,
                    steps = steps,
                    goal = goal,
                    isToday = offset == 0,
                    isGoalMet = steps >= goal
                )
            }
            WidgetDataCache.saveWeeklyData(context, computedDays)
            computedDays
        }

        val todayData = last7Days.last()
        val todaySteps = if (todayDataFast.isInitialized) todayDataFast.steps else todayData.steps
        val todayGoal = if (todayDataFast.isInitialized) todayDataFast.goal else todayData.goal
        val progressRatio = (todaySteps.toFloat() / todayGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
        val totalWeeklySteps = last7Days.dropLast(1).sumOf { it.steps } + todaySteps
        val goalsMetCount = last7Days.dropLast(1).count { it.isGoalMet } + (if (todaySteps >= todayGoal) 1 else 0)
        val avgDailySteps = if (last7Days.isNotEmpty()) totalWeeklySteps / last7Days.size else 0

        provideContent {
            GlanceTheme {
                WeeklyStepWidgetContent(
                    days = last7Days,
                    todaySteps = todaySteps,
                    todayGoal = todayGoal,
                    progressRatio = progressRatio,
                    totalWeeklySteps = totalWeeklySteps,
                    goalsMetCount = goalsMetCount,
                    avgDailySteps = avgDailySteps,
                    res = res
                )
            }
        }
    }
}

@Composable
private fun WeeklyStepWidgetContent(
    days: List<DayData>,
    todaySteps: Int,
    todayGoal: Int,
    progressRatio: Float,
    totalWeeklySteps: Int,
    goalsMetCount: Int,
    avgDailySteps: Int,
    res: android.content.Context
) {
    val size = LocalSize.current
    val width = size.width
    val height = size.height

    val isCompactHeight = height < 105.dp
    val isNarrow = width < 120.dp
    val isUltraCompact = isNarrow && isCompactHeight
    val isTall = height >= 260.dp

    val cardPadding = if (isUltraCompact || isNarrow) 8.dp else if (isCompactHeight) 10.dp else 14.dp
    val cardRadius = if (isUltraCompact) 18.dp else if (isTall) 28.dp else 24.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(cardRadius)
            .padding(cardPadding)
    ) {
        when {
            // 2x1 / 3x1 / 4x1 Horizontal Banner (< 105dp height)
            isCompactHeight -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$todaySteps",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = res.getString(R.string.out_of_goal, todayGoal),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Text(
                            text = res.getString(R.string.goals_met_days, goalsMetCount),
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    WeeklyBarsRow(
                        days = days,
                        maxBarHeight = 44.dp,
                        barWidth = 8.dp,
                        isCompact = true,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
            // Standard 2x2, 3x2, 4x2, Tall
            else -> {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Header: Steps & Goal & Streak Pill
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = res.getString(R.string.steps_count, todaySteps),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            Text(
                                text = res.getString(R.string.out_of_goal, todayGoal),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        // Streak / Goals met pill
                        Box(
                            modifier = GlanceModifier
                                .background(
                                    if (goalsMetCount >= 5) GlanceTheme.colors.primary else GlanceTheme.colors.surfaceVariant
                                )
                                .cornerRadius(12.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = res.getString(R.string.goals_met_days_short, goalsMetCount),
                                style = TextStyle(
                                    color = if (goalsMetCount >= 5) GlanceTheme.colors.onPrimary else GlanceTheme.colors.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    // 7-day bar chart
                    WeeklyBarsRow(
                        days = days,
                        maxBarHeight = if (height > 190.dp) 72.dp else 48.dp,
                        barWidth = if (width > 220.dp) 14.dp else 11.dp,
                        isCompact = false,
                        modifier = GlanceModifier.fillMaxWidth()
                    )

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    // Bottom Summary Cards: Total & Daily Average
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(GlanceTheme.colors.surfaceVariant)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Column {
                                Text(
                                    text = res.getString(R.string.total_7d_label),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = if (totalWeeklySteps >= 10000) {
                                        String.format(Locale.US, "%.1fk", totalWeeklySteps / 1000f)
                                    } else {
                                        "$totalWeeklySteps"
                                    },
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.width(6.dp))

                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(GlanceTheme.colors.surfaceVariant)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Column {
                                Text(
                                    text = res.getString(R.string.daily_avg_label),
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = if (avgDailySteps >= 10000) {
                                        String.format(Locale.US, "%.1fk", avgDailySteps / 1000f)
                                    } else {
                                        "$avgDailySteps"
                                    },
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
private fun WeeklyBarsRow(
    days: List<DayData>,
    maxBarHeight: Dp,
    barWidth: Dp,
    isCompact: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    val maxStepsInWeek = days.maxOfOrNull { it.steps }?.coerceAtLeast(6000) ?: 6000

    Row(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEachIndexed { index, day ->
            if (index > 0) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Bottom
            ) {
                // Goal indicator dot on top of bar (non-compact mode)
                if (!isCompact) {
                    if (day.isGoalMet) {
                        Box(
                            modifier = GlanceModifier
                                .size(4.dp)
                                .background(GlanceTheme.colors.primary)
                                .cornerRadius(2.dp)
                        ) {}
                    } else {
                        Spacer(modifier = GlanceModifier.size(4.dp))
                    }
                    Spacer(modifier = GlanceModifier.height(3.dp))
                }

                // Bar capsule
                val barFraction = (day.steps.toFloat() / maxStepsInWeek).coerceIn(0.08f, 1f)
                val fillHeight = (maxBarHeight.value * barFraction).dp

                Box(
                    modifier = GlanceModifier
                        .width(barWidth)
                        .height(maxBarHeight)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(barWidth / 2),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(fillHeight)
                            .background(
                                when {
                                    day.isToday -> GlanceTheme.colors.primary
                                    day.isGoalMet -> GlanceTheme.colors.primary
                                    else -> GlanceTheme.colors.secondary
                                }
                            )
                            .cornerRadius(barWidth / 2)
                    ) {}
                }

                Spacer(modifier = GlanceModifier.height(4.dp))

                // Day of week label
                if (day.isToday && !isCompact) {
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.primary)
                            .cornerRadius(6.dp)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = day.dayLabel,
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Text(
                        text = day.dayLabel,
                        style = TextStyle(
                            color = if (day.isToday) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}
