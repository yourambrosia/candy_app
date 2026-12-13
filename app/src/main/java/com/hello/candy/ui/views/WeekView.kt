/**
 * WeekView.kt
 *
 * Weekly steps dashboard with 7 vertical pills, metric chips, and daily chart.
 */
package com.hello.candy.ui.views

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.R
import com.hello.candy.data.StepEntry
import com.hello.candy.data.StepMetrics
import com.hello.candy.ui.components.DailyWalkingTimeChart
import com.hello.candy.ui.components.MetricChip
import com.hello.candy.ui.components.RollingStepCounter
import com.hello.candy.ui.components.WeeklyWalkingTimeChart
import com.hello.candy.ui.utils.HapticHelper
import java.text.SimpleDateFormat
import java.util.*

val CapsuleShape = RoundedCornerShape(percent = 50)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WeekView(
    history: List<StepEntry>,
    hourlyByDate: Map<String, IntArray> = emptyMap(),
    heightCm: Int = StepMetrics.DEFAULT_HEIGHT_CM,
    weightKg: Int = StepMetrics.DEFAULT_WEIGHT_KG
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentLocale = remember(context) {
        val config = context.resources.configuration
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) config.locales[0] else @Suppress("DEPRECATION") config.locale
    }

    val sdfRange = remember(currentLocale) { SimpleDateFormat("d MMM", currentLocale) }
    val sdfDay = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfSelectedDay = remember(currentLocale) { SimpleDateFormat("EEEE, d MMMM", currentLocale) }

    // Recompute week bounds only when the week changes (stable across recompositions within same week)
    val currentWeekKey = remember { Calendar.getInstance().get(Calendar.WEEK_OF_YEAR) }
    val dateRangeStr = remember(currentWeekKey, currentLocale) {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val startOfWeek = cal.time
        cal.add(Calendar.DAY_OF_WEEK, 6)
        val endOfWeek = cal.time
        "${sdfRange.format(startOfWeek)} – ${sdfRange.format(endOfWeek)}, ${Calendar.getInstance().get(Calendar.YEAR)}"
    }

    // Get week days dates — keyed on week number so it updates if the week rolls over
    val weekDates = remember(currentWeekKey) {
        val days = mutableListOf<String>()
        val c = Calendar.getInstance()
        c.firstDayOfWeek = Calendar.MONDAY
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        for (i in 0..6) {
            days.add(sdfDay.format(c.time))
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        days.toList()
    }

    val historyMap = remember(history) {
        history.associateBy { it.date }
    }

    val weekEntries = remember(historyMap, weekDates) {
        weekDates.map { date ->
            historyMap[date] ?: StepEntry(date, 0, 6000)
        }
    }

    val totalSteps = remember(weekEntries) { weekEntries.sumOf { it.steps } }
    val totalKm = remember(totalSteps, heightCm) { StepMetrics.stepsToKm(totalSteps, heightCm) }
    val totalKcal = remember(totalSteps, heightCm, weightKg) { StepMetrics.stepsToKcal(totalSteps, heightCm, weightKg) }
    val totalMinutes = remember(totalSteps) { (totalSteps * 0.008).toInt() }

    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }

    val activeEntry = if (selectedDayIndex != null) weekEntries.getOrNull(selectedDayIndex!!) else null
    val km = activeEntry?.let { StepMetrics.stepsToKm(it.steps, heightCm) } ?: totalKm
    val kcal = activeEntry?.let { StepMetrics.stepsToKcal(it.steps, heightCm, weightKg) } ?: totalKcal
    val minutes = activeEntry?.let { (it.steps * 0.008).toInt() } ?: totalMinutes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            // Header stats
            if (selectedDayIndex != null && activeEntry != null) {
                val selectedDateStr = weekDates[selectedDayIndex!!]
                val selectedDateFormatted = remember(selectedDateStr, currentLocale) {
                    runCatching {
                        val date = sdfDay.parse(selectedDateStr)
                        sdfSelectedDay.format(date!!)
                    }.getOrDefault(selectedDateStr)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedDateFormatted,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { selectedDayIndex = null },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear selection",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(dateRangeStr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RollingStepCounter(
                value = if (selectedDayIndex != null) (activeEntry?.steps ?: 0) else totalSteps,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                fontWeight = FontWeight.Bold,
                formatWithCommas = true
            )
        }

        item {
            val barGrow = remember { Animatable(0f) }
            LaunchedEffect(weekDates) {
                barGrow.snapTo(0f)
                barGrow.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
            }
            val goalStarShape = MaterialShapes.Sunny.toShape()

            // 7 vertical pills chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(vertical = 8.dp)
                    .graphicsLayer(), // Caches rendering to a hardware texture layer on GPU
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val weekLabels = stringResource(R.string.week_labels).split(",")
                weekEntries.forEachIndexed { index, entry ->
                    val targetProgress = (entry.steps.toFloat() / entry.goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val stagger = ((barGrow.value * 1.25f) - index * 0.035f).coerceIn(0f, 1f)
                    val progress = (targetProgress * stagger).coerceIn(0f, 1f)
                    val isSelected = selectedDayIndex == index
                    val goalMet = entry.goal > 0 && entry.steps >= entry.goal

                    val barWidth by animateDpAsState(
                        targetValue = if (isSelected) 26.dp else 18.dp,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
                        label = "week_bar_w_$index"
                    )
                    val colBgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                        label = "week_col_bg_$index"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colBgColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                HapticHelper.performButtonHaptic(context, haptic)
                                selectedDayIndex = if (selectedDayIndex == index) null else index
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        if (goalMet) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(goalStarShape)
                                    .background(if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        // Steps label above active bars
                        if (entry.steps > 0) {
                            Text(
                                text = if (entry.steps >= 1000) String.format(Locale.US, "%.1fk", entry.steps / 1000f) else "${entry.steps}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        } else {
                            Text(
                                text = "6k",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        // Vertical Progress Bar
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.75f)
                                .width(barWidth)
                                .clip(CapsuleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (progress > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight(progress)
                                        .fillMaxWidth()
                                        .clip(CapsuleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = weekLabels[index],
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            // Horizontal metric chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    MetricChip(Icons.Outlined.Place, stringResource(R.string.km), String.format(Locale.US, "%.1f", km), MaterialTheme.colorScheme.onSurface)
                }
                Box(modifier = Modifier.weight(1f)) {
                    val (timeVal, timeLabel) = if (minutes >= 60) {
                        String.format(Locale.US, "%.1f", minutes / 60f) to stringResource(R.string.hours)
                    } else {
                        "$minutes" to stringResource(R.string.time)
                    }
                    MetricChip(Icons.Outlined.Schedule, timeLabel, timeVal, MaterialTheme.colorScheme.onSurface)
                }
                Box(modifier = Modifier.weight(1f)) {
                    MetricChip(Icons.Outlined.LocalFireDepartment, stringResource(R.string.calories), String.format(Locale.US, "%.0f", kcal), MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        item {
            if (selectedDayIndex != null && activeEntry != null) {
                val selectedDateStr = weekDates[selectedDayIndex!!]
                DailyWalkingTimeChart(
                    title = stringResource(R.string.daily_time),
                    todayEntry = activeEntry,
                    hourlySteps = hourlyByDate[selectedDateStr],
                    dateStr = selectedDateStr
                )
            } else {
                WeeklyWalkingTimeChart(weekEntries = weekEntries)
            }
        }
    }
}
