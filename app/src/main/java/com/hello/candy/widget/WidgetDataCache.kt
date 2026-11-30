/**
 * WidgetDataCache.kt
 * 
 * Ultra-fast zero-latency in-memory cache for home screen widgets.
 * Eliminates slow Room database queries and SQLite locking during widget rendering.
 */
package com.hello.candy.widget

import android.content.Context
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object WidgetDataCache {
    private const val PREFS_NAME = "candy_widget_fast_cache"
    private const val KEY_STEPS = "fast_steps"
    private const val KEY_GOAL = "fast_goal"
    private const val KEY_DATE = "fast_date"
    private const val KEY_INITIALIZED = "fast_initialized"
    private const val KEY_WEEKLY_CACHE = "fast_weekly_cache"

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    data class FastTodayData(
        val steps: Int,
        val goal: Int,
        val date: String,
        val isInitialized: Boolean
    )

    fun getTodayData(context: Context): FastTodayData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().format(dateFormatter)
        val cachedDate = prefs.getString(KEY_DATE, "") ?: ""
        val isInitialized = prefs.getBoolean(KEY_INITIALIZED, false)
        val goal = prefs.getInt(KEY_GOAL, 6000).coerceAtLeast(1)

        return if (cachedDate == today && isInitialized) {
            val steps = prefs.getInt(KEY_STEPS, 0)
            FastTodayData(steps, goal, today, true)
        } else if (cachedDate.isNotEmpty() && cachedDate != today) {
            // Rolled over to a new day: steps reset to 0, goal preserved
            FastTodayData(0, goal, today, true)
        } else {
            FastTodayData(0, goal, today, isInitialized)
        }
    }

    fun setTodayData(context: Context, steps: Int, goal: Int, date: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_STEPS, steps)
            .putInt(KEY_GOAL, goal)
            .putString(KEY_DATE, date)
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    fun saveWeeklyData(context: Context, days: List<DayData>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encoded = days.joinToString(";") {
            "${it.dayLabel}|${it.steps}|${it.goal}|${it.isToday}"
        }
        prefs.edit().putString(KEY_WEEKLY_CACHE, encoded).apply()
    }

    fun getWeeklyData(context: Context): List<DayData>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_WEEKLY_CACHE, null) ?: return null
        if (raw.isBlank()) return null
        return try {
            raw.split(";").mapNotNull { part ->
                val items = part.split("|")
                if (items.size >= 4) {
                    DayData(
                        dayLabel = items[0],
                        steps = items[1].toInt(),
                        goal = items[2].toInt(),
                        isToday = items[3].toBoolean()
                    )
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }
}
