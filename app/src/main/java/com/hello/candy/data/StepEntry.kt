/**
 * StepEntry.kt
 * 
 * Room Entity representing a daily step count record (date, steps, and goal).
 */
package com.hello.candy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "step_history")
data class StepEntry(
    @PrimaryKey val date: String, // yyyy-MM-dd
    val steps: Int,
    val goal: Int
)
