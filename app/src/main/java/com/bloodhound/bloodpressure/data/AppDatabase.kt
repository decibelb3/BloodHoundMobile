package com.bloodhound.bloodpressure.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BloodPressureReading::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun bloodPressureDao(): BloodPressureDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE blood_pressure_readings ADD COLUMN heartRate INTEGER")
                db.execSQL(
                    "ALTER TABLE blood_pressure_readings ADD COLUMN timeOfDay TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL(
                    "ALTER TABLE blood_pressure_readings ADD COLUMN medicationTiming TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL(
                    "ALTER TABLE blood_pressure_readings ADD COLUMN activityTiming TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "blood_pressure_db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
