/**
 * StepMetrics.kt
 *
 * Shared calculations for distance (km) and calories (kcal) based on user height and weight,
 * plus fast synchronous lookups for background services and widgets.
 */
package com.hello.candy.data

import android.content.Context

object StepMetrics {
    const val DEFAULT_HEIGHT_CM = 175
    const val DEFAULT_WEIGHT_KG = 70

    /** Estimated stride length in meters (~0.415 * height). */
    fun strideLengthMeters(heightCm: Int): Double =
        (heightCm.coerceIn(100, 250) * 0.415) / 100.0

    /** Distance in kilometers for [steps] given [heightCm]. */
    fun stepsToKm(steps: Int, heightCm: Int = DEFAULT_HEIGHT_CM): Double =
        steps * strideLengthMeters(heightCm) / 1000.0

    /** Estimated walking calories (kcal) for [steps] given [heightCm] and [weightKg]. */
    fun stepsToKcal(
        steps: Int,
        heightCm: Int = DEFAULT_HEIGHT_CM,
        weightKg: Int = DEFAULT_WEIGHT_KG
    ): Double {
        val km = stepsToKm(steps, heightCm)
        val clampedWeight = weightKg.coerceIn(25, 300)
        return km * clampedWeight * 0.75
    }

    fun getFastHeightAndWeight(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)
        val h = prefs.getInt("user_height_cm", DEFAULT_HEIGHT_CM).coerceIn(100, 250)
        val w = prefs.getInt("user_weight_kg", DEFAULT_WEIGHT_KG).coerceIn(25, 300)
        return h to w
    }

    fun isGoalNotificationEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)
        return prefs.getBoolean("goal_notification_enabled", true)
    }
}
