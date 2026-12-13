/**
 * StepRepository.kt
 * 
 * Repository that abstracts data access for steps and app settings (SharedPreferences), 
 * serving as a single source of truth for the UI and Services.
 */
package com.hello.candy.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import androidx.glance.appwidget.updateAll
import com.hello.candy.service.GoalNotificationHelper
import com.hello.candy.widget.CircularStepWidget
import com.hello.candy.widget.StepWidget
import com.hello.candy.widget.WeeklyStepWidget
import com.hello.candy.widget.WidgetDataCache
import com.hello.candy.widget.WidgetLocaleHelper
import com.hello.candy.widget.DayData

class StepRepository(private val dao: StepDao, private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("steps_prefs", Context.MODE_PRIVATE)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    suspend fun triggerWidgetUpdate() {
        runCatching {
            syncFastCache()
            StepWidget().updateAll(context)
            CircularStepWidget().updateAll(context)
            WeeklyStepWidget().updateAll(context)
        }
    }

    suspend fun syncFastCache() {
        runCatching {
            val date = getTodayDate()
            val todayEntry = dao.getEntryByDate(date) ?: newDayEntry(date)
            WidgetDataCache.setTodayData(context, todayEntry.steps, todayEntry.goal, date)

            val today = LocalDate.now()
            val dayLetters = WidgetLocaleHelper.getDayOfWeekNarrowLetters(context)
            val last7Days = (6 downTo 0).map { offset ->
                val dayDate = today.minusDays(offset.toLong())
                val dateStr = dayDate.format(dateFormatter)
                val entry = dao.getEntryByDate(dateStr)
                val dayLetter = dayLetters[dayDate.dayOfWeek.value - 1]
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
            WidgetDataCache.saveWeeklyData(context, last7Days)
        }
    }

    /** New day starts with the most recent goal the user set (6000 only on the very first launch). */
    private suspend fun newDayEntry(date: String): StepEntry =
        StepEntry(date, 0, dao.getLatestGoal() ?: 6000)

    fun isPaused(): Boolean = prefs.getBoolean("is_paused", false)

    fun setPaused(paused: Boolean) {
        prefs.edit().putBoolean("is_paused", paused).apply()
    }

    fun getLastStepTime(): Long = prefs.getLong("last_step_time", 0L)

    fun updateLastStepTime() {
        prefs.edit().putLong("last_step_time", System.currentTimeMillis()).apply()
    }

    fun getAllTimeRecord(): Int = prefs.getInt("all_time_record_steps", 0)

    fun updateAllTimeRecord(steps: Int) {
        val currentMax = getAllTimeRecord()
        if (steps > currentMax) {
            prefs.edit().putInt("all_time_record_steps", steps).apply()
        }
    }

    fun getTodayDate(): String = LocalDate.now().format(dateFormatter)

    fun getStepHistory(): Flow<List<StepEntry>> = dao.getAllEntries()

    suspend fun getTodayEntry(): StepEntry {
        val date = getTodayDate()
        dao.insertIfAbsent(newDayEntry(date))
        val entry = dao.getEntryByDate(date) ?: newDayEntry(date)
        updateAllTimeRecord(entry.steps)
        WidgetDataCache.setTodayData(context, entry.steps, entry.goal, date)
        return entry
    }

    suspend fun addSteps(count: Int) {
        val date = getTodayDate()
        dao.insertIfAbsent(newDayEntry(date))
        val previousSteps = dao.getEntryByDate(date)?.steps ?: 0
        // Atomic SQL increment: safe for concurrent step events from several coroutines
        dao.incrementSteps(date, count)
        val hour = java.time.LocalTime.now().hour
        dao.ensureHour(date, hour)
        dao.incrementHour(date, hour, count)
        val updated = dao.getEntryByDate(date) ?: newDayEntry(date)
        updateLastStepTime()
        updateAllTimeRecord(updated.steps)
        if (count > 0) {
            GoalNotificationHelper.checkAndNotifyGoalReached(
                context = context,
                previousSteps = previousSteps,
                currentSteps = updated.steps,
                goal = updated.goal,
                todayDate = date
            )
        }
        WidgetDataCache.setTodayData(context, updated.steps, updated.goal, date)
        triggerWidgetUpdate()
    }

    suspend fun updateGoal(goal: Int) {
        val cappedGoal = goal.coerceIn(1, 99999)
        val date = getTodayDate()
        dao.insertIfAbsent(newDayEntry(date))
        dao.updateGoal(date, cappedGoal)
        val currentEntry = getTodayEntry()
        if (currentEntry.steps < cappedGoal && prefs.getString("last_goal_notified_date", null) == date) {
            prefs.edit().remove("last_goal_notified_date").apply()
        }
        WidgetDataCache.setTodayData(context, currentEntry.steps, cappedGoal, date)
        triggerWidgetUpdate()
    }

    suspend fun addStepsTest(additionalSteps: Int) {
        addSteps(additionalSteps)
    }
}
