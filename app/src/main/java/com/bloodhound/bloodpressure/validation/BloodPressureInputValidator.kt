package com.bloodhound.bloodpressure.validation

object BloodPressureInputValidator {

    val systolicRange = 70..250
    val diastolicRange = 40..150
    val heartRateRange = 30..220

    fun validateSystolicDiastolic(systolic: Int?, diastolic: Int?): String? {
        if (systolic == null || diastolic == null) {
            return "Systolic and diastolic must be whole numbers."
        }
        if (systolic !in systolicRange) {
            return "Systolic must be between ${systolicRange.first} and ${systolicRange.last}."
        }
        if (diastolic !in diastolicRange) {
            return "Diastolic must be between ${diastolicRange.first} and ${diastolicRange.last}."
        }
        return null
    }

    /** @return error message or null if blank (optional field) */
    fun validateHeartRateText(heartRateText: String): String? {
        val t = heartRateText.trim()
        if (t.isEmpty()) return null
        val hr = t.toIntOrNull() ?: return "Heart rate must be a whole number."
        if (hr !in heartRateRange) {
            return "Heart rate must be between ${heartRateRange.first} and ${heartRateRange.last}."
        }
        return null
    }

    fun parseHeartRateOrNull(heartRateText: String): Int? {
        val t = heartRateText.trim()
        if (t.isEmpty()) return null
        return t.toIntOrNull()
    }
}
