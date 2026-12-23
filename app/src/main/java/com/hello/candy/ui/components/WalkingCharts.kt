/**
 * WalkingCharts.kt
 *
 * Charts for daily (2-hour slots) and weekly walking time.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.R
import com.hello.candy.data.StepEntry
import com.hello.candy.ui.utils.HapticHelper
import java.util.*

@Composable
fun DailyWalkingTimeChart(
    title: String? = null,
    todayEntry: StepEntry?,
    hourlySteps: IntArray? = null,
    dateStr: String? = null
) {
    val chartTitle = title ?: stringResource(R.string.activity_title)
    val totalSteps = todayEntry?.steps ?: 0
    val totalMinutes = (totalSteps * 0.008).toInt()
    val totalTimeStr = if (totalMinutes >= 60) {
        stringResource(R.string.time_hours_minutes, totalMinutes / 60, totalMinutes % 60)
    } else {
        stringResource(R.string.time_minutes, totalMinutes)
    }

    // Compute 12 two-hour slots (00:00-02:00, 02:00-04:00, ..., 22:00-24:00) from real hourly steps
    val slots = remember(hourlySteps) {
        FloatArray(12) { i ->
            val stepsInSlot = if (hourlySteps != null && hourlySteps.size >= 24) {
                hourlySteps[2 * i] + hourlySteps[2 * i + 1]
            } else {
                0
            }
            stepsInSlot * 0.008f
        }
    }
    val hasHourlyData = remember(hourlySteps) {
        hourlySteps != null && hourlySteps.any { it > 0 }
    }

    val maxSlotValue = (slots.maxOrNull() ?: 1f).coerceAtLeast(10f)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val barGrow = remember { Animatable(0f) }
    LaunchedEffect(todayEntry?.date) {
        barGrow.snapTo(0f)
        barGrow.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
    }
    var selectedSlot by remember { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccessTimeFilled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = chartTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = totalTimeStr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 0 until 12) {
                    val valMin = slots[i]
                    val stagger = ((barGrow.value * 1.3f) - i * 0.025f).coerceIn(0f, 1f)
                    val targetFraction = (valMin / maxSlotValue).coerceIn(0.05f, 1f)
                    val fraction = if (valMin > 0f) (targetFraction * stagger).coerceIn(0.05f, 1f) else 0.05f
                    val isSelected = selectedSlot == i
                    val barWidth by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 12.dp,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
                        label = "slot_w_$i"
                    )
                    val barColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.secondary
                            valMin >= 1f -> primaryColor
                            else -> primaryColor.copy(alpha = 0.3f)
                        },
                        label = "slot_c_$i"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                HapticHelper.performButtonHaptic(context, haptic)
                                selectedSlot = if (isSelected) null else i
                            },
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (valMin >= 1f) {
                            Text(
                                text = "${valMin.toInt()}m",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.8f)
                                .width(barWidth)
                                .clip(CircleShape)
                                .background(trackColor),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(fraction)
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val timeLabels = listOf("00:00", "06:00", "12:00", "18:00", "24:00")
                timeLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (!hasHourlyData && totalSteps > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hourly_data_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun WeeklyWalkingTimeChart(weekEntries: List<StepEntry>) {
    val barGrow = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        barGrow.snapTo(0f)
        barGrow.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow))
    }

    val totalMinutes = remember(weekEntries) { weekEntries.sumOf { (it.steps * 0.008).toInt() } }
    val totalTimeStr = if (totalMinutes >= 60) {
        stringResource(R.string.time_hours_minutes, totalMinutes / 60, totalMinutes % 60)
    } else {
        stringResource(R.string.time_minutes, totalMinutes)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccessTimeFilled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.weekly_time),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = totalTimeStr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val weekLabels = stringResource(R.string.week_labels).split(",")
            val maxMinutes = (weekEntries.maxOfOrNull { (it.steps * 0.008).toInt() } ?: 60).coerceAtLeast(30)
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                weekEntries.forEachIndexed { index, entry ->
                    val min = (entry.steps * 0.008).toInt()
                    val stagger = ((barGrow.value * 1.25f) - index * 0.035f).coerceIn(0f, 1f)
                    val targetFraction = (min.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                    val fraction = if (min > 0) (targetFraction * stagger).coerceIn(0.05f, 1f) else 0.05f

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (min > 0) (stringResource(R.string.minutes_compact, min)) else "-",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (min > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.padding(bottom = 4.dp),
                            fontWeight = if (min > 0) FontWeight.Bold else FontWeight.Normal
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.75f)
                                .width(16.dp)
                                .clip(CircleShape)
                                .background(trackColor),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(fraction)
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(if (min > 0) primaryColor else primaryColor.copy(alpha = 0.3f))
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = weekLabels.getOrElse(index) { "" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (min > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
