/**
 * HourlySteps.kt
 *
 * Room Entity storing step counts aggregated by date and hour of day (0..23).
 */
package com.hello.candy.data

import androidx.room.Entity

@Entity(
    tableName = "hourly_steps",
    primaryKeys = ["date", "hour"]
)
data class HourlySteps(
    val date: String, // yyyy-MM-dd
    val hour: Int,    // 0..23
    val steps: Int
)
