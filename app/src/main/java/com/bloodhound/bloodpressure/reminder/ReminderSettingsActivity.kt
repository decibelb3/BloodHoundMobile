package com.bloodhound.bloodpressure.reminder

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat as AndroidDateFormat
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bloodhound.bloodpressure.R
import com.bloodhound.bloodpressure.databinding.ActivityReminderSettingsBinding
import com.bloodhound.bloodpressure.databinding.ItemReminderTimeRowBinding
import com.google.android.material.button.MaterialButton
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

class ReminderSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReminderSettingsBinding
    private lateinit var prefs: ReminderPreferences
    private val pendingMinutes = IntArray(ReminderPreferences.MAX_REMINDERS)

    private var pendingEnabled = false
    private var pendingCount = 1
    private var suppressSwitchEvent = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingEnabled = true
            applySwitchUi()
        } else {
            Toast.makeText(this, R.string.notifications_permission_required, Toast.LENGTH_LONG).show()
            pendingEnabled = false
            applySwitchUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReminderSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.reminder_settings_title)

        prefs = ReminderPreferences(this)
        pendingEnabled = prefs.remindersEnabled
        pendingCount = prefs.reminderCount
        for (i in pendingMinutes.indices) {
            pendingMinutes[i] = prefs.getSlotMinutesFromMidnight(i)
        }

        binding.sliderReminderCount.valueFrom = 1f
        binding.sliderReminderCount.valueTo = ReminderPreferences.MAX_REMINDERS.toFloat()
        binding.sliderReminderCount.stepSize = 1f
        binding.sliderReminderCount.value = pendingCount.toFloat()

        binding.sliderReminderCount.addOnChangeListener { _, value, _ ->
            pendingCount = value.toInt().coerceIn(1, ReminderPreferences.MAX_REMINDERS)
            updateCountLabel()
            renderTimeRows()
        }

        binding.switchRemindersEnabled.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchEvent) return@setOnCheckedChangeListener
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    suppressSwitchEvent = true
                    binding.switchRemindersEnabled.isChecked = false
                    suppressSwitchEvent = false
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return@setOnCheckedChangeListener
                }
            }
            pendingEnabled = isChecked
        }

        applySwitchUi()
        updateCountLabel()
        renderTimeRows()

        binding.buttonSaveSettings.setOnClickListener { saveSettings() }
    }

    private fun applySwitchUi() {
        suppressSwitchEvent = true
        binding.switchRemindersEnabled.isChecked = pendingEnabled
        suppressSwitchEvent = false
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = getSystemService(AlarmManager::class.java)
        return alarmManager.canScheduleExactAlarms()
    }

    private fun updateCountLabel() {
        binding.textReminderCount.text = getString(R.string.reminders_count_display, pendingCount)
    }

    private fun renderTimeRows() {
        binding.containerTimes.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (i in 0 until pendingCount) {
            val rowBinding = ItemReminderTimeRowBinding.inflate(inflater, binding.containerTimes, false)
            rowBinding.textSlotLabel.text = getString(R.string.reminder_time_slot, i + 1)
            val button = rowBinding.buttonPickTime
            button.text = formatMinutes(pendingMinutes[i])
            val slotIndex = i
            button.setOnClickListener {
                openTimePicker(slotIndex, button)
            }
            binding.containerTimes.addView(rowBinding.root)
        }
    }

    private fun openTimePicker(index: Int, button: MaterialButton) {
        val total = pendingMinutes[index]
        val hour = total / 60
        val minute = total % 60
        val use24h = AndroidDateFormat.is24HourFormat(this)
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(if (use24h) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(hour)
            .setMinute(minute)
            .build()
        picker.addOnPositiveButtonClickListener {
            val minutes = picker.hour * 60 + picker.minute
            pendingMinutes[index] = minutes.coerceIn(0, 23 * 60 + 59)
            button.text = formatMinutes(pendingMinutes[index])
        }
        picker.show(supportFragmentManager, "reminder_time_$index")
    }

    private fun formatMinutes(total: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, total / 60)
            set(Calendar.MINUTE, total % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(cal.time)
    }

    private fun saveSettings() {
        if (pendingEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) {
                Toast.makeText(this, R.string.notifications_permission_required, Toast.LENGTH_LONG).show()
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms()) {
                Toast.makeText(this, R.string.exact_alarm_permission_required, Toast.LENGTH_LONG).show()
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
                return
            }
        }

        prefs.remindersEnabled = pendingEnabled
        prefs.reminderCount = pendingCount
        for (i in pendingMinutes.indices) {
            prefs.setSlotMinutesFromMidnight(i, pendingMinutes[i])
        }

        ReminderScheduler.scheduleAll(this)
        Toast.makeText(this, R.string.reminder_settings_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
