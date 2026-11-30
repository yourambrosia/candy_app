/**
 * StepDatabase.kt
 * 
 * The primary Room Database class for the Candy app, providing DAOs 
 * for Step and Location data.
 */
package com.hello.candy.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [StepEntry::class, LocationPoint::class, VisitedPlace::class], version = 2, exportSchema = true)
abstract class StepDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao
    abstract fun locationDao(): LocationDao

    companion object {
        /**
         * Every schema change must bump the database version and add a Migration here,
         * so user data (step history, routes) is never wiped on app update.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Speeds up route queries sorted by time
                db.execSQL("CREATE INDEX IF NOT EXISTS index_location_points_timestamp ON location_points(timestamp)")
            }
        }

        private val MIGRATIONS = arrayOf(MIGRATION_1_2)

        @Volatile
        private var INSTANCE: StepDatabase? = null

        fun getDatabase(context: Context): StepDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StepDatabase::class.java,
                    "step_database"
                )
                .addMigrations(*MIGRATIONS)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
