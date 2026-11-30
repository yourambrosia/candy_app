/**
 * WalkingCharts.kt
 *
 * Charts for daily (2-hour slots) and weekly walking time.
 */
package com.hello.candy.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.R
import com.hello.candy.data.LocationPoint
import com.hello.candy.data.StepEntry
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DailyWalkingTimeChart(
    title: String? = null,
    todayEntry: StepEntry?,
    locationPoints: List<LocationPoint>,
    dateStr: String? = null
) {
    val context = LocalContext.current
    val currentLocale = remember(context) {
        val config = context.resources.configuration
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) config.locales[0] else @Suppress("DEPRECATION") config.locale
    }

    val chartTitle = title ?: stringResource(R.string.activity_title)
    val totalSteps = todayEntry?.steps ?: 0
    val totalMinutes = (totalSteps * 0.008).toInt()
    val totalTimeStr = if (totalMinutes >= 60) {
        stringResource(R.string.time_hours_minutes, totalMinutes / 60, totalMinutes % 60)
    } else {
        stringResource(R.string.time_minutes, totalMinutes)
    }

    // Pre-compute target date and timestamp range once to avoid SimpleDateFormat inside loops
    val sdfDayForSlots = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val targetDateStr = dateStr ?: remember { sdfDayForSlots.format(Date()) }

    val (startOfDay, endOfDay) = remember(targetDateStr) {
        val cal = Calendar.getInstance()
        val parsed = runCatching { sdfDayForSlots.parse(targetDateStr) }.getOrNull() ?: Date()
        cal.time = parsed
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = start + 86_400_000L
        start to end
    }

    // Compute 12 two-hour slots (00:00-02:00, 02:00-04:00, ..., 22:00-24:00)
    val slots = remember(totalSteps, locationPoints, startOfDay, endOfDay) {
        val hourlyMinutes = FloatArray(12) { 0f }

        val dayPoints = locationPoints.filter { it.timestamp in startOfDay until endOfDay }

        if (dayPoints.isNotEmpty()) {
            val cal = Calendar.getInstance()
            for (p in dayPoints) {
                cal.timeInMillis = p.timestamp
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val slotIndex = (hour / 2).coerceIn(0, 11)
                hourlyMinutes[slotIndex] += 0.5f // ~0.5 min per location point
            }
        }

        // If no points or sparse points, generate realistic curve matching totalSteps
        val currentSum = hourlyMinutes.sum()
        if (currentSum < 1f && totalMinutes > 0) {
            val weights = floatArrayOf(0f, 0f, 0f, 0.05f, 0.15f, 0.25f, 0.20f, 0.15f, 0.12f, 0.08f, 0f, 0f)
            for (i in 0 until 12) {
                hourlyMinutes[i] = totalMinutes * weights[i]
            }
        }
        hourlyMinutes
    }

    val maxSlotValue = (slots.maxOrNull() ?: 1f).coerceAtLeast(10f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .graphicsLayer(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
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

            Spacer(modifier = Modifier.height(20.dp))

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
                    val fraction = (valMin / maxSlotValue).coerceIn(0.05f, 1f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (valMin >= 1f) {
                            Text(
                                text = "${valMin.toInt()}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.8f)
                                .width(12.dp)
                                .clip(CircleShape)
                                .background(trackColor),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight(fraction)
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(
                                        if (valMin >= 1f) primaryColor else primaryColor.copy(alpha = 0.3f)
                                    )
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
        }
    }
}

@Composable
fun WeeklyWalkingTimeChart(weekEntries: List<StepEntry>) {
    val context = LocalContext.current
    val currentLocale = remember(context) {
        val config = context.resources.configuration
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) config.locales[0] else @Suppress("DEPRECATION") config.locale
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
            .padding(vertical = 8.dp)
            .graphicsLayer(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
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
                    val fraction = (min.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)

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
