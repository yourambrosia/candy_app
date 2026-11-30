/**
 * LocationPoint.kt
 * 
 * Room Entity representing a single raw/filtered location point on the map.
 */
package com.hello.candy.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "location_points", indices = [Index(value = ["timestamp"])])
data class LocationPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)
