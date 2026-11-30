/**
 * VisitedPlace.kt
 * 
 * Room Entity representing a place the user has stayed at, including 
 * arrival time, departure time, and geocoded address.
 */
package com.hello.candy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "visited_places")
data class VisitedPlace(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val arrivalTime: Long,
    val departureTime: Long,
    val latitude: Double,
    val longitude: Double
)
