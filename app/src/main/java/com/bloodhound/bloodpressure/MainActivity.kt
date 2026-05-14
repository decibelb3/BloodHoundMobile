package com.bloodhound.bloodpressure

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bloodhound.bloodpressure.data.AppDatabase
import com.bloodhound.bloodpressure.data.BloodPressureRepository
import com.bloodhound.bloodpressure.databinding.ActivityMainBinding
import com.bloodhound.bloodpressure.reminder.ReminderSettingsActivity
import com.bloodhound.bloodpressure.ui.BloodPressureAdapter
import com.bloodhound.bloodpressure.ui.BloodPressureViewModel
import com.bloodhound.bloodpressure.ui.BloodPressureViewModelFactory
import com.bloodhound.bloodpressure.ui.ReadingTimePickerUi
import com.bloodhound.bloodpressure.ui.StoredDayTimeCodec
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val viewModel: BloodPressureViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val repo = BloodPressureRepository(db.bloodPressureDao())
        BloodPressureViewModelFactory(repo)
    }

    /** Local 'today' date with the hour/minute the user chose for this reading. */
    private var readingTimeMillis: Long = 0L

    private var medicationTimeSet: Boolean = false
    private var medicationTimeMillis: Long = 0L

    private var activityTimeSet: Boolean = false
    private var activityTimeMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        resetReadingTimeToNow()
        clearAuxTimes()

        binding.buttonReadingTime.setOnClickListener {
            ReadingTimePickerUi.show(
                this,
                readingTimeMillis,
                preserveCalendarDate = false,
                fragmentTag = "main_reading_time",
            ) { picked ->
                readingTimeMillis = picked
                binding.buttonReadingTime.text =
                    ReadingTimePickerUi.formatTime(this, readingTimeMillis)
                reanchorAuxTimesToReadingDay()
            }
        }

        binding.buttonMedicationTime.setOnClickListener {
            val seed =
                if (medicationTimeSet) medicationTimeMillis else readingTimeMillis
            ReadingTimePickerUi.show(
                this,
                seed,
                preserveCalendarDate = true,
                fragmentTag = "main_medication_time",
            ) { picked ->
                medicationTimeSet = true
                medicationTimeMillis = picked
                updateMedicationTimeLabel()
            }
        }
        binding.buttonMedicationTime.setOnLongClickListener {
            medicationTimeSet = false
            updateMedicationTimeLabel()
            true
        }

        binding.buttonActivityTime.setOnClickListener {
            val seed = if (activityTimeSet) activityTimeMillis else readingTimeMillis
            ReadingTimePickerUi.show(
                this,
                seed,
                preserveCalendarDate = true,
                fragmentTag = "main_activity_time",
            ) { picked ->
                activityTimeSet = true
                activityTimeMillis = picked
                updateActivityTimeLabel()
            }
        }
        binding.buttonActivityTime.setOnLongClickListener {
            activityTimeSet = false
            updateActivityTimeLabel()
            true
        }

        val adapter = BloodPressureAdapter { reading ->
            startActivity(
                EditReadingActivity.createIntent(this, reading.id),
            )
        }
        binding.recyclerReadings.layoutManager = LinearLayoutManager(this)
        binding.recyclerReadings.adapter = adapter

        viewModel.readings.observe(this) { list ->
            adapter.submitList(list)
        }

        viewModel.errorMessage.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.saveSucceeded.observe(this) { success ->
            if (success != null) {
                hideSoftKeyboard()
                binding.editSystolic.text?.clear()
                binding.editDiastolic.text?.clear()
                binding.editHeartRate.text?.clear()
                resetReadingTimeToNow()
                clearAuxTimes()
                viewModel.consumeSaveSucceeded()
            }
        }

        binding.buttonSave.setOnClickListener {
            viewModel.clearError()
            val saveStarted = viewModel.saveReading(
                binding.editSystolic.text?.toString().orEmpty(),
                binding.editDiastolic.text?.toString().orEmpty(),
                binding.editHeartRate.text?.toString().orEmpty(),
                readingTimeMillis,
                if (medicationTimeSet) StoredDayTimeCodec.encode(medicationTimeMillis) else "",
                if (activityTimeSet) StoredDayTimeCodec.encode(activityTimeMillis) else "",
            )
            if (saveStarted) {
                hideSoftKeyboard()
            }
        }
    }

    private fun updateMedicationTimeLabel() {
        binding.buttonMedicationTime.text =
            if (medicationTimeSet) {
                ReadingTimePickerUi.formatTime(this, medicationTimeMillis)
            } else {
                getString(R.string.reading_time_hint)
            }
    }

    private fun updateActivityTimeLabel() {
        binding.buttonActivityTime.text =
            if (activityTimeSet) {
                ReadingTimePickerUi.formatTime(this, activityTimeMillis)
            } else {
                getString(R.string.reading_time_hint)
            }
    }

    private fun clearAuxTimes() {
        medicationTimeSet = false
        activityTimeSet = false
        updateMedicationTimeLabel()
        updateActivityTimeLabel()
    }

    private fun reanchorAuxTimesToReadingDay() {
        if (medicationTimeSet) {
            medicationTimeMillis =
                StoredDayTimeCodec.copyTimeToNewDayAnchor(medicationTimeMillis, readingTimeMillis)
        }
        if (activityTimeSet) {
            activityTimeMillis =
                StoredDayTimeCodec.copyTimeToNewDayAnchor(activityTimeMillis, readingTimeMillis)
        }
        updateMedicationTimeLabel()
        updateActivityTimeLabel()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_reminders -> {
                startActivity(Intent(this, ReminderSettingsActivity::class.java))
                true
            }
            R.id.action_charts -> {
                startActivity(Intent(this, ChartActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun hideSoftKeyboard() {
        val view = currentFocus ?: binding.root
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        binding.root.clearFocus()
        binding.root.requestFocus()
    }

    private fun resetReadingTimeToNow() {
        val c = Calendar.getInstance()
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        readingTimeMillis = c.timeInMillis
        binding.buttonReadingTime.text =
            ReadingTimePickerUi.formatTime(this, readingTimeMillis)
    }
}
