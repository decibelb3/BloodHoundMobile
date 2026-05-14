package com.bloodhound.bloodpressure.ui

import android.content.Context
import java.util.Calendar
import java.util.Locale

/** Stores a local time-of-day as `HH:mm` (24h) in existing TEXT columns. */
object StoredDayTimeCodec {

    fun encode(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%02d:%02d",
            c.get(Calendar.HOUR_OF_DAY),
            c.get(Calendar.MINUTE),
        )
    }

    /** [dayAnchorMillis] supplies the calendar date; stored value is hour:minute only. */
    fun decodeToMillis(dayAnchorMillis: Long, stored: String): Long? {
        val parts = stored.trim().split(':')
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return Calendar.getInstance().apply {
            timeInMillis = dayAnchorMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun copyTimeToNewDayAnchor(timeMillis: Long, newDayAnchorMillis: Long): Long {
        val src = Calendar.getInstance().apply { timeInMillis = timeMillis }
        return Calendar.getInstance().apply {
            timeInMillis = newDayAnchorMillis
            set(Calendar.HOUR_OF_DAY, src.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, src.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** Locale-formatted clock time for list rows; legacy free text returned as-is. */
    fun displayLine(context: Context, dayAnchorMillis: Long, stored: String): String {
        if (stored.isBlank()) return ""
        val millis = decodeToMillis(dayAnchorMillis, stored)
        return if (millis != null) {
            ReadingTimePickerUi.formatTime(context, millis)
        } else {
            stored
        }
    }
}
