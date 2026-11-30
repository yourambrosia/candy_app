/**
 * AchievementsScreen.kt
 * 
 * UI screen displaying user achievements/milestones for step tracking.
 */
package com.hello.candy.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.candy.data.StepEntry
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
    val icon: ImageVector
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
                icon = Icons.AutoMirrored.Filled.DirectionsWalk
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
                icon = Icons.AutoMirrored.Filled.DirectionsWalk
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
                icon = Icons.AutoMirrored.Filled.DirectionsRun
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
                icon = Icons.Default.Star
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
                icon = Icons.Default.EmojiEvents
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
                icon = Icons.Default.DateRange
            )
        )
    }

    val unlockedCount = remember(achievements) { achievements.count { it.isUnlocked } }
    val totalCount = achievements.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {


        item {
            // Trophies Progress Card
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
                            text = stringResource(R.string.ach_unlocked_trophies),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$unlockedCount / $totalCount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (unlockedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        items(achievements, key = { it.id }) { item ->
            AchievementCard(item)
        }
    }
}

@Composable
fun AchievementCard(achievement: Achievement) {
    val isUnlocked = achievement.isUnlocked
    val progressFraction = (achievement.currentProgress.toFloat() / achievement.maxProgress.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icon Box (shows Checkmark when unlocked, Lock when locked)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isUnlocked) Icons.Default.Check else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isUnlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp)
                    )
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar & label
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
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
