/**
 * StepDao.kt
 * 
 * Room Data Access Object (DAO) for saving and querying daily step 
 * entries in the database.
 */
package com.hello.candy.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {
    @Query("SELECT * FROM step_history ORDER BY date DESC")
    fun getAllEntries(): Flow<List<StepEntry>>

    @Query("SELECT * FROM step_history WHERE date = :date LIMIT 1")
    suspend fun getEntryByDate(date: String): StepEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entry: StepEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<StepEntry>)

    @Query("SELECT goal FROM step_history ORDER BY date DESC LIMIT 1")
    suspend fun getLatestGoal(): Int?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entry: StepEntry): Long

    @Query("UPDATE step_history SET steps = MAX(0, steps + :count) WHERE date = :date")
    suspend fun incrementSteps(date: String, count: Int)

    @Query("UPDATE step_history SET steps = :steps WHERE date = :date")
    suspend fun updateSteps(date: String, steps: Int)

    @Query("UPDATE step_history SET goal = :goal WHERE date = :date")
    suspend fun updateGoal(date: String, goal: Int)
}
