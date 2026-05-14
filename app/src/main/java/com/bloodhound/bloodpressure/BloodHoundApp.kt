package com.bloodhound.bloodpressure

import android.app.Application
import com.bloodhound.bloodpressure.reminder.ReminderAlarmReceiver
import com.bloodhound.bloodpressure.reminder.ReminderScheduler

class BloodHoundApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ReminderAlarmReceiver.ensureChannel(this)
        ReminderScheduler.scheduleAll(this)
    }
}
