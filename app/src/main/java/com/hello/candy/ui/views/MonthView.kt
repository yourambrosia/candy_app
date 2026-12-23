/**
 * MonthView.kt
 *
 * Monthly calendar grid with day ring progress and daily detail cards.
 */
package com.hello.candy.ui.views

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.hello.candy.ui.components.RollingStepCounter
import com.hello.candy.ui.utils.HapticHelper
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.R
import com.hello.candy.data.StepEntry
import com.hello.candy.data.StepMetrics
import com.hello.candy.ui.components.MetricChip
import java.text.SimpleDateFormat
import java.util.*

private data class MonthInfo(
    val year: Int,
    val month: Int,
    val start: Date,
    val end: Date,
    val maxDays: Int
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MonthView(
    history: List<StepEntry>,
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
    val sdfMonthYear = remember(currentLocale) { SimpleDateFormat("LLLL yyyy", currentLocale) }
    val sdfDay = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfSelectedHeader = remember(currentLocale) { SimpleDateFormat("EEEE, d MMMM", currentLocale) }

    var monthOffset by remember { mutableIntStateOf(0) }

    val monthInfo = remember(monthOffset) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH)
        val start = cal.time
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, maxDays)
        val end = cal.time
        MonthInfo(y, m, start, end, maxDays)
    }

    val monthTitle = remember(monthInfo.start, currentLocale) {
        sdfMonthYear.format(monthInfo.start).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(currentLocale) else it.toString()
        }
    }
    val dateRangeStr = remember(monthInfo.start, monthInfo.end, currentLocale) {
        "${sdfRange.format(monthInfo.start)} – ${sdfRange.format(monthInfo.end)}, ${monthInfo.year}"
    }

    val (calendarDays, calendarDayNumbers) = remember(monthInfo) {
        val days = mutableListOf<String?>()
        val nums = mutableListOf<Int?>()
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, monthInfo.year)
            set(Calendar.MONTH, monthInfo.month)
            set(Calendar.DAY_OF_MONTH, 1)
        }

        // Offset for Monday
        val startDayOfWeek = c.get(Calendar.DAY_OF_WEEK)
        val offset = (startDayOfWeek - Calendar.MONDAY + 7) % 7
        for (i in 0 until offset) {
            days.add(null)
            nums.add(null)
        }

        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        for (d in 1..monthInfo.maxDays) {
            val dayCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, monthInfo.year)
                set(Calendar.MONTH, monthInfo.month)
                set(Calendar.DAY_OF_MONTH, d)
            }
            days.add(formatter.format(dayCal.time))
            nums.add(d)
        }

        while (days.size % 7 != 0) {
            days.add(null)
            nums.add(null)
        }
        days.toList() to nums.toList()
    }

    val todayStr = remember { sdfDay.format(Date()) }
    var selectedDateStr by remember { mutableStateOf<String?>(todayStr) }

    // Calculate stats
    val historyMap = remember(history) {
        history.associateBy { it.date }
    }
    val monthEntries = remember(historyMap, calendarDays) {
        calendarDays.filterNotNull().map { dateStr ->
            historyMap[dateStr] ?: StepEntry(dateStr, 0, 6000)
        }
    }
    val totalSteps = remember(monthEntries) { monthEntries.sumOf { it.steps } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Month Header with Prev/Next navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateRangeStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledIconButton(
                        onClick = {
                            HapticHelper.performButtonHaptic(context, haptic)
                            monthOffset--
                            selectedDateStr = null
                        },
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Month",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            if (monthOffset < 0) {
                                HapticHelper.performButtonHaptic(context, haptic)
                                monthOffset++
                                selectedDateStr = if (monthOffset == 0) todayStr else null
                            }
                        },
                        enabled = monthOffset < 0,
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next Month",
                            modifier = Modifier.size(18.dp),
                            tint = if (monthOffset < 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            RollingStepCounter(
                value = totalSteps,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                fontWeight = FontWeight.Bold,
                formatWithCommas = true
            )
        }

        item {
            // Calendar Grid Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val weekLabels = stringResource(R.string.week_labels).split(",")
                weekLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        item {
            val gridPop = remember { Animatable(1f) }
            LaunchedEffect(monthOffset) {
                gridPop.snapTo(0.92f)
                gridPop.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow))
            }
            val selectedDayShape = MaterialShapes.Cookie9Sided.toShape()
            val infiniteTransition = rememberInfiniteTransition(label = "month_day_spin")
            val selectedDaySpin by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 18000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "month_cookie_rot"
            )

            // Calendar grid box — uses String dates for safe equality, no Calendar mutation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = gridPop.value
                        scaleY = gridPop.value
                    },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rowsCount = calendarDays.size / 7
                for (r in 0 until rowsCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (c in 0..6) {
                            val dateStr = calendarDays[r * 7 + c]
                            val dayNum = calendarDayNumbers[r * 7 + c]
                            val isSelected = dateStr != null && dateStr == selectedDateStr

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .then(
                                        if (dateStr != null) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                HapticHelper.performButtonHaptic(context, haptic)
                                                selectedDateStr = if (isSelected) null else dateStr
                                            }
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (dateStr != null && dayNum != null) {
                                    val entry = historyMap[dateStr]
                                    val steps = entry?.steps ?: 0
                                    val goal = entry?.goal ?: 6000
                                    val progress = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .graphicsLayer { rotationZ = selectedDaySpin }
                                                .clip(selectedDayShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    } else {
                                        val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        val progressColor = MaterialTheme.colorScheme.primary
                                        Canvas(modifier = Modifier.size(34.dp)) {
                                            drawCircle(
                                                color = trackColor,
                                                radius = size.minDimension / 2,
                                                style = Stroke(width = 2.dp.toPx())
                                            )
                                            if (progress > 0) {
                                                drawArc(
                                                    color = progressColor,
                                                    startAngle = -90f,
                                                    sweepAngle = progress * 360f,
                                                    useCenter = false,
                                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                                )
                                            }
                                        }
                                    }

                                    // Day Number
                                    Text(
                                        text = "$dayNum",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    // Empty dot placeholder
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedDateStr != null) {
            item {
                val selDateStr = selectedDateStr!!
                val selEntry = historyMap[selDateStr] ?: StepEntry(selDateStr, 0, 6000)
                val selKm = StepMetrics.stepsToKm(selEntry.steps, heightCm)
                val selKcal = StepMetrics.stepsToKcal(selEntry.steps, heightCm, weightKg)
                val selMinutes = (selEntry.steps * 0.008).toInt()
                // Parse selDateStr back to a Date for the header formatter
                val selHeaderText = remember(selDateStr) {
                    runCatching { sdfSelectedHeader.format(sdfDay.parse(selDateStr) ?: Date()) }.getOrDefault(selDateStr)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selHeaderText,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { selectedDateStr = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = String.format(Locale.US, "%,d", selEntry.steps),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.of_steps, selEntry.goal),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearWavyProgressIndicator(
                            progress = { (selEntry.steps.toFloat() / selEntry.goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                MetricChip(Icons.Filled.Place, stringResource(R.string.km), String.format(Locale.US, "%.1f", selKm), MaterialTheme.colorScheme.onSurface)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                val (timeVal, timeLabel) = if (selMinutes >= 60) {
                                    String.format(Locale.US, "%.1f", selMinutes / 60f) to stringResource(R.string.hours)
                                } else {
                                    "$selMinutes" to stringResource(R.string.time)
                                }
                                MetricChip(Icons.Filled.AccessTimeFilled, timeLabel, timeVal, MaterialTheme.colorScheme.onSurface)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                MetricChip(Icons.Filled.LocalFireDepartment, stringResource(R.string.calories), String.format(Locale.US, "%.0f", selKcal), MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }

        if (selectedDateStr == null) {
            item {
                // Horizontal metric chips (Month total)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val km = StepMetrics.stepsToKm(totalSteps, heightCm)
                    val kcal = StepMetrics.stepsToKcal(totalSteps, heightCm, weightKg)
                    val totalMinutes = (totalSteps * 0.008).toInt()
                    val totalHours = totalMinutes / 60f
                    val hoursFormatted = if (totalHours >= 100f) {
                        String.format(Locale.US, "%.0f", totalHours)
                    } else if (totalHours > 0f) {
                        String.format(Locale.US, "%.1f", totalHours)
                    } else {
                        "0"
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        MetricChip(Icons.Filled.Place, stringResource(R.string.km), String.format(Locale.US, "%.1f", km), MaterialTheme.colorScheme.onSurface)
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MetricChip(Icons.Filled.AccessTimeFilled, stringResource(R.string.hours), hoursFormatted, MaterialTheme.colorScheme.onSurface)
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MetricChip(Icons.Filled.LocalFireDepartment, stringResource(R.string.calories), String.format(Locale.US, "%.0f", kcal), MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
