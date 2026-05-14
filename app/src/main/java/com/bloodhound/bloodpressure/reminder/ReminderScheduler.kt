package com.bloodhound.bloodpressure.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_REMINDER_ALARM = "com.bloodhound.bloodpressure.ACTION_REMINDER_ALARM"

    private const val BASE_REQUEST_CODE = 7_042

    fun scheduleAll(context: Context) {
        val app = context.applicationContext
        cancelAll(app)
        val prefs = ReminderPreferences(app)
        if (!prefs.remindersEnabled) return

        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val count = prefs.reminderCount
        for (i in 0 until count) {
            val minutes = prefs.getSlotMinutesFromMidnight(i)
            val triggerAt = nextTriggerMillis(minutes)
            val operation = alarmPendingIntent(app, i)
            val showIntent = alarmShowPendingIntent(app, i)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                    operation,
                )
            } else {
                @Suppress("DEPRECATION")
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
        }
    }

    fun cancelAll(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until ReminderPreferences.MAX_REMINDERS) {
            val pi = alarmPendingIntent(app, i)
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun alarmPendingIntent(context: Context, index: Int): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER_ALARM
            putExtra(ReminderAlarmReceiver.EXTRA_SLOT_INDEX, index)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            }
        return PendingIntent.getBroadcast(
            context,
            BASE_REQUEST_CODE + index,
            intent,
            flags,
        )
    }

    private fun alarmShowPendingIntent(context: Context, index: Int): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            }
        return PendingIntent.getActivity(
            context,
            BASE_REQUEST_CODE + ReminderPreferences.MAX_REMINDERS + index,
            launch,
            flags,
        )
    }

    private fun nextTriggerMillis(minutesFromMidnight: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, minutesFromMidnight / 60)
            set(Calendar.MINUTE, minutesFromMidnight % 60)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
