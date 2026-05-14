package com.bloodhound.bloodpressure.data

import kotlinx.coroutines.flow.Flow

class BloodPressureRepository(private val dao: BloodPressureDao) {

    val allReadings: Flow<List<BloodPressureReading>> = dao.getAllReadings()

    fun readingById(id: Long): Flow<BloodPressureReading?> = dao.getReadingById(id)

    suspend fun getReadingOnce(id: Long): BloodPressureReading? = dao.getReadingByIdOnce(id)

    suspend fun saveReading(
        systolic: Int,
        diastolic: Int,
        recordedAtMillis: Long,
        heartRate: Int?,
        timeOfDay: String,
        medicationTiming: String,
        activityTiming: String,
    ) {
        dao.insertReading(
            BloodPressureReading(
                systolic = systolic,
                diastolic = diastolic,
                recordedAtMillis = recordedAtMillis,
                heartRate = heartRate,
                timeOfDay = timeOfDay,
                medicationTiming = medicationTiming,
                activityTiming = activityTiming,
            ),
        )
    }

    suspend fun updateReading(reading: BloodPressureReading) {
        dao.updateReading(reading)
    }
}
