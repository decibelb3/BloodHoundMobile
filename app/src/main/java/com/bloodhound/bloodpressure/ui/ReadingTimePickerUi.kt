package com.bloodhound.bloodpressure.ui

import android.content.Context
import androidx.fragment.app.FragmentActivity
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar

object ReadingTimePickerUi {

    fun formatTime(context: Context, millis: Long): String {
        return android.text.format.DateFormat.getTimeFormat(context).format(millis)
    }

    /**
     * Opens a clock dialog. [preserveCalendarDate] true keeps the local calendar date from [seedMillis]
     * and only changes hour/minute (edit flow). false uses today's date (new reading on main screen).
     * @param fragmentTag unique tag for [androidx.fragment.app.DialogFragment.show]
     */
    fun show(
        activity: FragmentActivity,
        seedMillis: Long,
        preserveCalendarDate: Boolean,
        fragmentTag: String,
        onPicked: (pickedMillis: Long) -> Unit,
    ) {
        val seed = Calendar.getInstance().apply { timeInMillis = seedMillis }
        val clock24 = android.text.format.DateFormat.is24HourFormat(activity)
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(if (clock24) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(seed.get(Calendar.HOUR_OF_DAY))
            .setMinute(seed.get(Calendar.MINUTE))
            .build()
        picker.addOnPositiveButtonClickListener {
            val out = if (preserveCalendarDate) {
                Calendar.getInstance().apply {
                    timeInMillis = seedMillis
                    set(Calendar.HOUR_OF_DAY, picker.hour)
                    set(Calendar.MINUTE, picker.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            } else {
                Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, picker.hour)
                    set(Calendar.MINUTE, picker.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            }
            onPicked(out.timeInMillis)
        }
        picker.show(activity.supportFragmentManager, fragmentTag)
    }
}
