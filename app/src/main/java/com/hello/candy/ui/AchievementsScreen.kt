/**
 * AchievementsScreen.kt
 * 
 * UI screen displaying user achievements/milestones for step tracking.
 */
package com.hello.candy.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.res.stringResource
import com.hello.candy.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.hello.candy.data.StepEntry
import com.hello.candy.ui.utils.HapticHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val currentProgress: Int,
    val maxProgress: Int,
    val progressLabel: String,
    val icon: ImageVector,
    val polygon: RoundedPolygon
)

fun calculateMax10kStreak(history: List<StepEntry>): Int {
    if (history.isEmpty()) return 0
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val sortedDates = history
        .mapNotNull { entry ->
            runCatching { sdf.parse(entry.date) }
                .getOrNull()
                ?.let { date -> date to entry.steps }
        }
        .sortedBy { it.first }

    var maxStreak = 0
    var currentStreak = 0
    var prevDate: Date? = null

    val calPrev = Calendar.getInstance()
    val calCurr = Calendar.getInstance()

    for ((date, steps) in sortedDates) {
        if (steps >= 10000) {
            if (prevDate == null) {
                currentStreak = 1
            } else {
                calPrev.time = prevDate
                calPrev.add(Calendar.DAY_OF_YEAR, 1)
                calCurr.time = date

                if (calPrev.get(Calendar.YEAR) == calCurr.get(Calendar.YEAR) &&
                    calPrev.get(Calendar.DAY_OF_YEAR) == calCurr.get(Calendar.DAY_OF_YEAR)
                ) {
                    currentStreak++
                } else {
                    currentStreak = 1
                }
            }
            prevDate = date
            if (currentStreak > maxStreak) {
                maxStreak = currentStreak
            }
        } else {
            currentStreak = 0
            prevDate = null
        }
    }
    return maxStreak
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementsScreen(viewModel: MainViewModel) {
    val history by viewModel.history.collectAsState()
    val maxHistorySteps = remember(history) { history.maxOfOrNull { it.steps } ?: 0 }
    val savedRecord = remember { viewModel.getAllTimeRecord() }
    val allTimeRecordSteps = remember(maxHistorySteps, savedRecord) {
        val record = maxOf(maxHistorySteps, savedRecord)
        if (record > savedRecord) {
            viewModel.updateAllTimeRecord(record)
        }
        record
    }
    val maxStreak10k = remember(history) { calculateMax10kStreak(history) }

    val context = LocalContext.current

    val achievements = remember(allTimeRecordSteps, maxStreak10k, context.resources.configuration) {
        listOf(
            Achievement(
                id = "daily_10k",
                title = context.getString(R.string.ach_title_10k),
                description = context.getString(R.string.ach_desc_10k),
                isUnlocked = allTimeRecordSteps >= 10000,
                currentProgress = allTimeRecordSteps.coerceAtMost(10000),
                maxProgress = 10000,
                progressLabel = if (allTimeRecordSteps >= 10000) {
                    context.getString(R.string.ach_record_done, String.format(Locale.US, "%,d", allTimeRecordSteps))
                } else {
                    context.getString(R.string.ach_record_progress, String.format(Locale.US, "%,d", allTimeRecordSteps), "10 000")
                },
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                polygon = MaterialShapes.Sunny
            ),
            Achievement(
                id = "daily_20k",
                title = context.getString(R.string.ach_title_20k),
                description = context.getString(R.string.ach_desc_20k),
                isUnlocked = allTimeRecordSteps >= 20000,
                currentProgress = allTimeRecordSteps.coerceAtMost(20000),
                maxProgress = 20000,
                progressLabel = if (allTimeRecordSteps >= 20000) {
                    context.getString(R.string.ach_record_done, String.format(Locale.US, "%,d", allTimeRecordSteps))
                } else {
                    context.getString(R.string.ach_record_progress, String.format(Locale.US, "%,d", allTimeRecordSteps), "20 000")
                },
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                polygon = MaterialShapes.Cookie9Sided
            ),
            Achievement(
                id = "daily_30k",
                title = context.getString(R.string.ach_title_30k),
                description = context.getString(R.string.ach_desc_30k),
                isUnlocked = allTimeRecordSteps >= 30000,
                currentProgress = allTimeRecordSteps.coerceAtMost(30000),
                maxProgress = 30000,
                progressLabel = if (allTimeRecordSteps >= 30000) {
                    context.getString(R.string.ach_record_done, String.format(Locale.US, "%,d", allTimeRecordSteps))
                } else {
                    context.getString(R.string.ach_record_progress, String.format(Locale.US, "%,d", allTimeRecordSteps), "30 000")
                },
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                polygon = MaterialShapes.Clover8Leaf
            ),
            Achievement(
                id = "daily_40k",
                title = context.getString(R.string.ach_title_40k),
                description = context.getString(R.string.ach_desc_40k),
                isUnlocked = allTimeRecordSteps >= 40000,
                currentProgress = allTimeRecordSteps.coerceAtMost(40000),
                maxProgress = 40000,
                progressLabel = if (allTimeRecordSteps >= 40000) {
                    context.getString(R.string.ach_record_done, String.format(Locale.US, "%,d", allTimeRecordSteps))
                } else {
                    context.getString(R.string.ach_record_progress, String.format(Locale.US, "%,d", allTimeRecordSteps), "40 000")
                },
                icon = Icons.Default.Star,
                polygon = MaterialShapes.Gem
            ),
            Achievement(
                id = "daily_50k",
                title = context.getString(R.string.ach_title_50k),
                description = context.getString(R.string.ach_desc_50k),
                isUnlocked = allTimeRecordSteps >= 50000,
                currentProgress = allTimeRecordSteps.coerceAtMost(50000),
                maxProgress = 50000,
                progressLabel = if (allTimeRecordSteps >= 50000) {
                    context.getString(R.string.ach_record_done, String.format(Locale.US, "%,d", allTimeRecordSteps))
                } else {
                    context.getString(R.string.ach_record_progress, String.format(Locale.US, "%,d", allTimeRecordSteps), "50 000")
                },
                icon = Icons.Default.EmojiEvents,
                polygon = MaterialShapes.Cookie6Sided
            ),
            Achievement(
                id = "streak_10k_7d",
                title = context.getString(R.string.ach_weekly_title),
                description = context.getString(R.string.ach_weekly_desc),
                isUnlocked = maxStreak10k >= 7,
                currentProgress = maxStreak10k.coerceAtMost(7),
                maxProgress = 7,
                progressLabel = if (maxStreak10k >= 7) {
                    context.getString(R.string.ach_streak_unlocked, maxStreak10k)
                } else {
                    context.getString(R.string.ach_streak_progress, maxStreak10k)
                },
                icon = Icons.Default.DateRange,
                polygon = MaterialShapes.Clover4Leaf
            )
        )
    }

    val unlockedCount = remember(achievements) { achievements.count { it.isUnlocked } }
    val totalCount = achievements.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {


        item {
            val infiniteTransition = rememberInfiniteTransition(label = "hero_trophy_spin")
            val heroSpin by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 30000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "hero_badge_rot"
            )
            val heroShape = MaterialShapes.Cookie9Sided.toShape()
            val heroJump = remember { Animatable(0f) }
            val heroScaleX = remember { Animatable(1f) }
            val heroScaleY = remember { Animatable(1f) }
            val heroScope = rememberCoroutineScope()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        heroScope.launch {
                            heroScaleX.animateTo(1.16f, tween(70))
                            heroScaleY.animateTo(0.84f, tween(70))
                            launch { heroJump.animateTo(-14f, tween(130, easing = FastOutSlowInEasing)) }
                            launch { heroScaleX.animateTo(0.90f, tween(130)) }
                            launch { heroScaleY.animateTo(1.14f, tween(130)) }
                            kotlinx.coroutines.delay(130)
                            launch { heroJump.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)) }
                            launch { heroScaleX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) }
                            launch { heroScaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) }
                        }
                    },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .graphicsLayer {
                                        translationY = heroJump.value.dp.toPx()
                                        scaleX = heroScaleX.value
                                        scaleY = heroScaleY.value
                                        rotationZ = heroSpin
                                    }
                                    .clip(heroShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .graphicsLayer { rotationZ = -heroSpin }
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.ach_unlocked_trophies),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$unlockedCount / $totalCount",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearWavyProgressIndicator(
                        progress = { (unlockedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        items(achievements, key = { it.id }) { item ->
            AchievementCard(item)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AchievementCard(achievement: Achievement) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val isUnlocked = achievement.isUnlocked
    val progressFraction = (achievement.currentProgress.toFloat() / achievement.maxProgress.toFloat()).coerceIn(0f, 1f)

    val cardScale = remember { Animatable(1f) }
    val medalJump = remember { Animatable(0f) }
    val medalScaleX = remember { Animatable(1f) }
    val medalScaleY = remember { Animatable(1f) }
    val medalSpin = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "medal_idle_${achievement.id}")
    val idleSpin by if (isUnlocked) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "medal_spin_${achievement.id}"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val medalShape = achievement.polygon.toShape()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale.value
                scaleY = cardScale.value
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                HapticHelper.performButtonHaptic(context, haptic)
                scope.launch {
                    cardScale.snapTo(0.96f)
                    cardScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                }
                scope.launch {
                    // Anticipation crouch before jump
                    launch { medalJump.animateTo(3f, tween(70)) }
                    launch { medalScaleX.animateTo(1.18f, tween(70)) }
                    launch { medalScaleY.animateTo(0.80f, tween(70)) }
                    kotlinx.coroutines.delay(70)
                    // Launch upward with stretch & crisp turn
                    launch { medalJump.animateTo(-18f, tween(140, easing = FastOutSlowInEasing)) }
                    launch { medalScaleX.animateTo(0.88f, tween(140)) }
                    launch { medalScaleY.animateTo(1.16f, tween(140)) }
                    launch {
                        medalSpin.animateTo(
                            medalSpin.value + 45f,
                            spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    kotlinx.coroutines.delay(140)
                    // Spring landing back to rest
                    launch { medalJump.animateTo(0f, spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMedium)) }
                    launch { medalScaleX.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)) }
                    launch { medalScaleY.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)) }
                }
            },
        shape = RoundedCornerShape(24.dp),
        color = if (isUnlocked) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            translationY = medalJump.value.dp.toPx()
                            scaleX = medalScaleX.value
                            scaleY = medalScaleY.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .graphicsLayer { rotationZ = idleSpin + medalSpin.value }
                            .clip(medalShape)
                            .background(
                                if (isUnlocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) achievement.icon else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .size(25.dp)
                                .graphicsLayer { rotationZ = -(idleSpin + medalSpin.value) }
                        )
                    }

                    if (isUnlocked) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = achievement.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = achievement.progressLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(progressFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearWavyProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
