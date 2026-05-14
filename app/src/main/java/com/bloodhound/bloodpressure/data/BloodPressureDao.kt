package com.bloodhound.bloodpressure.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BloodPressureDao {

    @Query("SELECT * FROM blood_pressure_readings ORDER BY recordedAtMillis DESC")
    fun getAllReadings(): Flow<List<BloodPressureReading>>

    @Query("SELECT * FROM blood_pressure_readings WHERE id = :id")
    fun getReadingById(id: Long): Flow<BloodPressureReading?>

    @Query("SELECT * FROM blood_pressure_readings WHERE id = :id LIMIT 1")
    suspend fun getReadingByIdOnce(id: Long): BloodPressureReading?

    @Insert
    suspend fun insertReading(reading: BloodPressureReading): Long

    @Update
    suspend fun updateReading(reading: BloodPressureReading)
}
