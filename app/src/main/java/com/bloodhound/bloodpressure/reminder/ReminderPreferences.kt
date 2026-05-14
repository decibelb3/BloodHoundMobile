package com.bloodhound.bloodpressure.reminder

import android.content.Context

class ReminderPreferences(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var remindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    var reminderCount: Int
        get() = prefs.getInt(KEY_COUNT, DEFAULT_COUNT).coerceIn(1, MAX_REMINDERS)
        set(value) {
            prefs.edit().putInt(KEY_COUNT, value.coerceIn(1, MAX_REMINDERS)).apply()
        }

    fun getSlotMinutesFromMidnight(index: Int): Int {
        val key = minuteKey(index)
        if (!prefs.contains(key)) {
            return DEFAULT_MINUTES.getOrElse(index) { 9 * 60 }
        }
        return prefs.getInt(key, 9 * 60).coerceIn(0, 23 * 60 + 59)
    }

    fun setSlotMinutesFromMidnight(index: Int, totalMinutes: Int) {
        prefs.edit().putInt(minuteKey(index), totalMinutes.coerceIn(0, 23 * 60 + 59)).apply()
    }

    private fun minuteKey(index: Int) = "${KEY_MIN_PREFIX}$index"

    companion object {
        private const val PREFS_NAME = "bloodhound_bp_reminders"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_COUNT = "count"
        private const val KEY_MIN_PREFIX = "min_"
        const val MAX_REMINDERS = 8
        private const val DEFAULT_COUNT = 3
        private val DEFAULT_MINUTES = intArrayOf(
            8 * 60,
            13 * 60,
            19 * 60,
            7 * 60 + 30,
            12 * 60,
            17 * 60,
            21 * 60,
            9 * 60,
        )
    }
}
