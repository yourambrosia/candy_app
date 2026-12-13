/**
 * TodayScreen.kt
 *
 * The dashboard view with HorizontalPager for Day / Week / Month tab pages.
 */
package com.hello.candy.ui.views

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.R
import com.hello.candy.data.LocationPoint
import com.hello.candy.data.StepMetrics
import com.hello.candy.ui.IndicatorStyle
import com.hello.candy.ui.MainViewModel
import com.hello.candy.ui.components.DailyWalkingTimeChart
import com.hello.candy.ui.components.ExpressiveCircularProgress
import com.hello.candy.ui.components.GoalDialog
import com.hello.candy.ui.components.MetricChip
import com.hello.candy.ui.utils.HapticHelper
import java.util.*

@Composable
fun TodayScreen(
    viewModel: MainViewModel,
    selectedPeriodIdx: Int,
    onPeriodSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val todayEntry by viewModel.todayEntry.collectAsState()
    val isPaused by viewModel.isPaused
    val isWalking by viewModel.isWalking
    val history by viewModel.history.collectAsState()
    val hourlyByDate by viewModel.hourlyByDate.collectAsState()
    val userHeightCm by viewModel.userHeightCm.collectAsState()
    val userWeightKg by viewModel.userWeightKg.collectAsState()
    var showGoalDialog by remember { mutableStateOf(false) }
    val showDesignTool by viewModel.showDesignTool.collectAsState()

    val waveFreq by viewModel.waveFrequency.collectAsState()
    val waveAmp by viewModel.waveAmplitude.collectAsState()
    val waveRes by viewModel.waveResolution.collectAsState()
    val indicatorStyle by viewModel.indicatorStyle.collectAsState()

    val pagerState = rememberPagerState(
        initialPage = selectedPeriodIdx.coerceIn(0, 2),
        pageCount = { 3 }
    )

    // Synchronize pager when the period toggle in top bar is clicked
    LaunchedEffect(selectedPeriodIdx) {
        if (pagerState.currentPage != selectedPeriodIdx) {
            pagerState.animateScrollToPage(selectedPeriodIdx)
        }
    }

    // Synchronize top bar period toggle when user swipes horizontally
    LaunchedEffect(pagerState.currentPage) {
        if (selectedPeriodIdx != pagerState.currentPage) {
            HapticHelper.performTopBarHaptic(context, haptic)
            onPeriodSelected(pagerState.currentPage)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { targetIdx ->
            when (targetIdx) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ExpressiveCircularProgress(
                                progress = { 
                                    val actual = (todayEntry?.steps?.toFloat() ?: 0f) / (todayEntry?.goal ?: 6000).coerceAtLeast(1)
                                    if (actual <= 0.015f) 0.015f else actual
                                },
                                modifier = Modifier.size(280.dp).graphicsLayer(),
                                isWalking = isWalking,
                                isPaused = isPaused,
                                color = if (isPaused) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 6.dp,
                                amplitude = waveAmp.dp,
                                frequency = waveFreq,
                                resolution = waveRes,
                                indicatorStyle = indicatorStyle
                            )

                            // Pause button at Top-Left
                            FilledIconButton(
                                onClick = {
                                    HapticHelper.performButtonHaptic(context, haptic)
                                    viewModel.togglePause()
                                },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 8.dp, top = 12.dp)
                                    .size(44.dp),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = "Toggle Pause",
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Pencil / Edit Goal button at Top-Right
                            FilledIconButton(
                                onClick = {
                                    HapticHelper.performButtonHaptic(context, haptic)
                                    showGoalDialog = true
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 8.dp, top = 12.dp)
                                    .size(44.dp),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Goal",
                                    modifier = Modifier.size(22.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Centered Text inside Circle
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.today),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${todayEntry?.steps ?: 0}",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                                    fontWeight = FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.of_steps, todayEntry?.goal ?: 6000),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }

                    item {
                        val steps = todayEntry?.steps ?: 0
                        val km = StepMetrics.stepsToKm(steps, userHeightCm)
                        val kcal = StepMetrics.stepsToKcal(steps, userHeightCm, userWeightKg)
                        val minutes = (steps * 0.008).toInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                MetricChip(Icons.Outlined.Place, stringResource(R.string.km), String.format(Locale.US, "%.1f", km), MaterialTheme.colorScheme.onSurface)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                MetricChip(Icons.Outlined.Schedule, stringResource(R.string.time), "$minutes", MaterialTheme.colorScheme.onSurface)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                MetricChip(Icons.Outlined.LocalFireDepartment, stringResource(R.string.calories), String.format(Locale.US, "%.0f", kcal), MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    item {
                        val targetDate = todayEntry?.date ?: java.time.LocalDate.now().toString()
                        DailyWalkingTimeChart(
                            todayEntry = todayEntry,
                            hourlySteps = hourlyByDate[targetDate]
                        )
                    }

                    if (showDesignTool) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(stringResource(R.string.design_tool_label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Row {
                                            IconButton(onClick = { viewModel.undo() }) {
                                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                                            }
                                            IconButton(onClick = { viewModel.redo() }) {
                                                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                                            }
                                            TextButton(onClick = { viewModel.setShowDesignTool(false) }) {
                                                Text(stringResource(R.string.done_label), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = stringResource(R.string.pointer_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val chips = listOf(
                                            IndicatorStyle.WAVY_THUMB to (stringResource(R.string.style_wavy)),
                                            IndicatorStyle.STATIC_THUMB to (stringResource(R.string.style_static)),
                                            IndicatorStyle.GAP to (stringResource(R.string.style_none))
                                        )
                                        chips.forEach { (style, labelText) ->
                                            val isSelected = indicatorStyle == style
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.updateIndicatorStyle(style) },
                                                label = {
                                                    Text(
                                                        text = labelText,
                                                        maxLines = 1,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Text(stringResource(R.string.frequency_label, waveFreq.toInt()), style = MaterialTheme.typography.labelMedium)
                                    Slider(
                                        value = waveFreq, 
                                        onValueChange = { viewModel.updateWaveFrequency(it) }, 
                                        onValueChangeFinished = { viewModel.onValueChangeFinished() },
                                        valueRange = 10f..50f
                                    )
                                    
                                    Text(stringResource(R.string.amplitude_label, waveAmp.toInt()), style = MaterialTheme.typography.labelMedium)
                                    Slider(
                                        value = waveAmp, 
                                        onValueChange = { viewModel.updateWaveAmplitude(it) }, 
                                        onValueChangeFinished = { viewModel.onValueChangeFinished() },
                                        valueRange = 2f..20f
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
                1 -> {
                    Box(modifier = Modifier.fillMaxSize().graphicsLayer()) {
                        WeekView(
                            history = history,
                            hourlyByDate = hourlyByDate,
                            heightCm = userHeightCm,
                            weightKg = userWeightKg
                        )
                    }
                }
                2 -> {
                    Box(modifier = Modifier.fillMaxSize().graphicsLayer()) {
                        MonthView(
                            history = history,
                            heightCm = userHeightCm,
                            weightKg = userWeightKg
                        )
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        GoalDialog(
            currentGoal = todayEntry?.goal ?: 6000,
            onDismiss = { showGoalDialog = false },
            onConfirm = { goal, testSteps ->
                viewModel.updateGoal(goal)
                if (testSteps != 0) viewModel.addStepsTest(testSteps)
                showGoalDialog = false
            }
        )
    }
}

data class Session(
    val id: Int,
    val startTime: Long,
    val endTime: Long,
    val steps: Int,
    val distanceMeters: Double
)

fun getTodaySessions(points: List<LocationPoint>): List<Session> {
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    
    val todayPoints = points.filter { it.timestamp >= todayStart }.sortedBy { it.timestamp }
    if (todayPoints.isEmpty()) return emptyList()
    
    val sessions = mutableListOf<Session>()
    var currentSessionPoints = mutableListOf<LocationPoint>()
    
    for (point in todayPoints) {
        if (currentSessionPoints.isEmpty()) {
            currentSessionPoints.add(point)
        } else {
            val lastPoint = currentSessionPoints.last()
            if (point.timestamp - lastPoint.timestamp > 5 * 60 * 1000) { // 5 minutes gap
                sessions.add(createSessionFromPoints(sessions.size + 1, currentSessionPoints))
                currentSessionPoints = mutableListOf(point)
            } else {
                currentSessionPoints.add(point)
            }
        }
    }
    if (currentSessionPoints.isNotEmpty()) {
        sessions.add(createSessionFromPoints(sessions.size + 1, currentSessionPoints))
    }
    return sessions.reversed()
}

private fun createSessionFromPoints(id: Int, points: List<LocationPoint>): Session {
    val start = points.first().timestamp
    val end = points.last().timestamp
    
    var distance = 0.0
    for (i in 0 until points.size - 1) {
        val results = FloatArray(1)
        android.location.Location.distanceBetween(
            points[i].latitude, points[i].longitude,
            points[i + 1].latitude, points[i + 1].longitude,
            results
        )
        distance += results[0]
    }
    
    val steps = (distance / 0.75).toInt()
    return Session(id, start, end, steps, distance)
}
