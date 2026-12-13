/**
 * TodayScreen.kt
 *
 * The dashboard view with HorizontalPager for Day / Week / Month tab pages.
 */
package com.hello.candy.ui.views

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.hello.candy.ui.MainViewModel
import com.hello.candy.ui.components.DailyWalkingTimeChart
import com.hello.candy.ui.components.ExpressiveCircularProgress
import com.hello.candy.ui.components.GoalConfettiBurst
import com.hello.candy.ui.components.GoalDialog
import com.hello.candy.ui.components.MetricChip
import com.hello.candy.ui.components.MorphIconButton
import com.hello.candy.ui.components.RingDesignSheet
import com.hello.candy.ui.components.RollingStepCounter
import com.hello.candy.ui.utils.HapticHelper
import java.util.*

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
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
    var showRingDesignSheet by remember { mutableStateOf(false) }

    val waveFreq by viewModel.waveFrequency.collectAsState()
    val waveAmp by viewModel.waveAmplitude.collectAsState()
    val waveRes by viewModel.waveResolution.collectAsState()
    val ringStrokeWidth by viewModel.ringStrokeWidth.collectAsState()
    val indicatorStyle by viewModel.indicatorStyle.collectAsState()

    val pagerState = rememberPagerState(
        initialPage = selectedPeriodIdx.coerceIn(0, 2),
        pageCount = { 3 }
    )

    var targetProgrammaticPage by remember { mutableStateOf<Int?>(null) }
    var isUserDragging by remember { mutableStateOf(false) }
    val currentPeriodIdx by rememberUpdatedState(selectedPeriodIdx)
    val currentOnPeriodSelected by rememberUpdatedState(onPeriodSelected)

    LaunchedEffect(pagerState.interactionSource) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> isUserDragging = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> isUserDragging = false
            }
        }
    }

    // Synchronize pager when the period toggle in top bar is clicked or dragged
    LaunchedEffect(selectedPeriodIdx) {
        if (pagerState.currentPage != selectedPeriodIdx) {
            targetProgrammaticPage = selectedPeriodIdx
            try {
                pagerState.animateScrollToPage(selectedPeriodIdx)
            } finally {
                if (targetProgrammaticPage == selectedPeriodIdx) {
                    targetProgrammaticPage = null
                }
            }
        }
    }

    // Synchronize top bar immediately when user releases swipe finger (not while holding halfway)
    LaunchedEffect(pagerState) {
        snapshotFlow { Triple(isUserDragging, pagerState.targetPage, targetProgrammaticPage) }
            .collect { (dragging, target, progTarget) ->
                if (!dragging && progTarget == null && currentPeriodIdx != target) {
                    HapticHelper.performTopBarHaptic(context, haptic)
                    currentOnPeriodSelected(target)
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize()
    ) { targetIdx ->
        when (targetIdx) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                    item {
                        val currentSteps = todayEntry?.steps ?: 0
                        val currentGoal = (todayEntry?.goal ?: 6000).coerceAtLeast(1)
                        var confettiBurstKey by remember { mutableIntStateOf(0) }
                        var wasGoalMet by remember { mutableStateOf(currentSteps >= currentGoal) }

                        LaunchedEffect(currentSteps >= currentGoal) {
                            val nowMet = currentSteps >= currentGoal
                            if (nowMet && !wasGoalMet) {
                                confettiBurstKey++
                            }
                            wasGoalMet = nowMet
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(284.dp)
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onLongClick = {
                                            HapticHelper.performButtonHaptic(context, haptic)
                                            showRingDesignSheet = true
                                        },
                                        onClick = {
                                            if (currentSteps >= currentGoal) {
                                                HapticHelper.performButtonHaptic(context, haptic)
                                                confettiBurstKey++
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ExpressiveCircularProgress(
                                    progress = {
                                        val actual = currentSteps.toFloat() / currentGoal
                                        if (actual <= 0.015f) 0.015f else actual
                                    },
                                    modifier = Modifier.size(280.dp).graphicsLayer(),
                                    isWalking = isWalking,
                                    isPaused = isPaused,
                                    color = if (isPaused) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeWidth = ringStrokeWidth.dp,
                                    amplitude = waveAmp.dp,
                                    frequency = waveFreq,
                                    resolution = waveRes,
                                    indicatorStyle = indicatorStyle
                                )

                                // Centered Rolling Counter inside Circle (tap when goal met to replay confetti, long-press to customize ring)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(R.string.today),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    RollingStepCounter(
                                        value = currentSteps,
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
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

                            GoalConfettiBurst(
                                burstKey = confettiBurstKey,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Morphing Pause / Play button at Top-Left (Cookie9Sided <-> Square)
                            MorphIconButton(
                                toggled = isPaused,
                                onClick = {
                                    HapticHelper.performButtonHaptic(context, haptic)
                                    viewModel.togglePause()
                                },
                                icon = Icons.Default.Pause,
                                toggledIcon = Icons.Default.PlayArrow,
                                restingPolygon = MaterialShapes.Cookie9Sided,
                                toggledPolygon = MaterialShapes.Square,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                toggledContainerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                toggledContentColor = MaterialTheme.colorScheme.onPrimary,
                                size = 48.dp,
                                iconSize = 24.dp,
                                contentDescription = "Toggle Pause",
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 6.dp, top = 10.dp)
                            )

                            // Morphing Edit Goal button at Top-Right (Sunny <-> Clover4Leaf)
                            MorphIconButton(
                                toggled = showGoalDialog,
                                onClick = {
                                    HapticHelper.performButtonHaptic(context, haptic)
                                    showGoalDialog = true
                                },
                                icon = Icons.Default.Edit,
                                restingPolygon = MaterialShapes.Sunny,
                                toggledPolygon = MaterialShapes.Clover4Leaf,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                toggledContainerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                toggledContentColor = MaterialTheme.colorScheme.onPrimary,
                                size = 48.dp,
                                iconSize = 22.dp,
                                contentDescription = "Edit Goal",
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = 6.dp, top = 10.dp)
                            )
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

    if (showRingDesignSheet) {
        RingDesignSheet(
            viewModel = viewModel,
            onDismiss = { showRingDesignSheet = false }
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
