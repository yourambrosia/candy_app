/**
 * LocationDao.kt
 * 
 * Room Data Access Object (DAO) for saving and querying location points 
 * and visited places in the database.
 */
package com.hello.candy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: LocationPoint)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<LocationPoint>)

    @Query("SELECT * FROM location_points ORDER BY timestamp ASC")
    fun getAllPoints(): Flow<List<LocationPoint>>

    @Query("DELETE FROM location_points")
    suspend fun clearPoints()

    @Query("DELETE FROM location_points WHERE timestamp >= :start AND timestamp <= :end")
    suspend fun deletePointsInRange(start: Long, end: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisitedPlace(place: VisitedPlace)

    @Query("SELECT * FROM visited_places ORDER BY arrivalTime DESC")
    fun getAllVisitedPlaces(): Flow<List<VisitedPlace>>

    @Query("DELETE FROM visited_places")
    suspend fun clearVisitedPlaces()

    @Query("DELETE FROM visited_places WHERE arrivalTime >= :start AND arrivalTime <= :end")
    suspend fun deleteVisitedPlacesInRange(start: Long, end: Long)
}
