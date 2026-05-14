package com.bloodhound.bloodpressure.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blood_pressure_readings")
data class BloodPressureReading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val systolic: Int,
    val diastolic: Int,
    val recordedAtMillis: Long,
    val heartRate: Int? = null,
    val timeOfDay: String = "",
    val medicationTiming: String = "",
    val activityTiming: String = "",
)
