package com.bloodhound.bloodpressure

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.bloodhound.bloodpressure.data.AppDatabase
import com.bloodhound.bloodpressure.data.BloodPressureRepository
import com.bloodhound.bloodpressure.databinding.ActivityEditReadingBinding
import com.bloodhound.bloodpressure.ui.EditReadingViewModel
import com.bloodhound.bloodpressure.ui.EditReadingViewModelFactory
import com.bloodhound.bloodpressure.ui.ReadingTimePickerUi
import com.bloodhound.bloodpressure.ui.StoredDayTimeCodec

class EditReadingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditReadingBinding

    private val readingId: Long by lazy {
        intent.getLongExtra(EXTRA_READING_ID, -1L)
    }

    private val viewModel: EditReadingViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val repo = BloodPressureRepository(db.bloodPressureDao())
        EditReadingViewModelFactory(readingId, repo)
    }

    private var fieldsApplied = false
    private var editReadingTimeMillis: Long = 0L

    private var medicationTimeSet: Boolean = false
    private var medicationTimeMillis: Long = 0L

    private var activityTimeSet: Boolean = false
    private var activityTimeMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditReadingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.edit_reading_title)

        if (readingId <= 0L) {
            Toast.makeText(this, R.string.reading_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.buttonReadingTime.isEnabled = false
        binding.buttonMedicationTime.isEnabled = false
        binding.buttonActivityTime.isEnabled = false

        binding.buttonReadingTime.setOnClickListener {
            ReadingTimePickerUi.show(
                this,
                editReadingTimeMillis,
                preserveCalendarDate = true,
                fragmentTag = "edit_reading_time",
            ) { picked ->
                editReadingTimeMillis = picked
                binding.buttonReadingTime.text =
                    ReadingTimePickerUi.formatTime(this, editReadingTimeMillis)
                reanchorAuxTimesToReadingDay()
            }
        }

        binding.buttonMedicationTime.setOnClickListener {
            val seed =
                if (medicationTimeSet) medicationTimeMillis else editReadingTimeMillis
            ReadingTimePickerUi.show(
                this,
                seed,
                preserveCalendarDate = true,
                fragmentTag = "edit_medication_time",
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
            val seed = if (activityTimeSet) activityTimeMillis else editReadingTimeMillis
            ReadingTimePickerUi.show(
                this,
                seed,
                preserveCalendarDate = true,
                fragmentTag = "edit_activity_time",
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

        viewModel.reading.observe(this) { reading ->
            if (reading == null || fieldsApplied) return@observe
            fieldsApplied = true
            binding.editSystolic.setText(reading.systolic.toString())
            binding.editDiastolic.setText(reading.diastolic.toString())
            binding.editHeartRate.setText(reading.heartRate?.toString().orEmpty())
            editReadingTimeMillis = reading.recordedAtMillis
            binding.buttonReadingTime.isEnabled = true
            binding.buttonMedicationTime.isEnabled = true
            binding.buttonActivityTime.isEnabled = true
            binding.buttonReadingTime.text =
                ReadingTimePickerUi.formatTime(this, editReadingTimeMillis)

            val medMillis = StoredDayTimeCodec.decodeToMillis(
                reading.recordedAtMillis,
                reading.medicationTiming,
            )
            if (medMillis != null) {
                medicationTimeSet = true
                medicationTimeMillis = medMillis
            } else {
                medicationTimeSet = false
            }
            updateMedicationTimeLabel()

            val actMillis = StoredDayTimeCodec.decodeToMillis(
                reading.recordedAtMillis,
                reading.activityTiming,
            )
            if (actMillis != null) {
                activityTimeSet = true
                activityTimeMillis = actMillis
            } else {
                activityTimeSet = false
            }
            updateActivityTimeLabel()
        }

        viewModel.errorMessage.observe(this) { message ->
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.saveSucceeded.observe(this) { success ->
            if (success != null) {
                val view = currentFocus ?: binding.root
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(view.windowToken, 0)
                Toast.makeText(this, R.string.reading_saved, Toast.LENGTH_SHORT).show()
                viewModel.consumeSaveSucceeded()
                finish()
            }
        }

        binding.buttonSave.setOnClickListener {
            viewModel.clearError()
            viewModel.saveEdits(
                binding.editSystolic.text?.toString().orEmpty(),
                binding.editDiastolic.text?.toString().orEmpty(),
                binding.editHeartRate.text?.toString().orEmpty(),
                editReadingTimeMillis,
                if (medicationTimeSet) StoredDayTimeCodec.encode(medicationTimeMillis) else "",
                if (activityTimeSet) StoredDayTimeCodec.encode(activityTimeMillis) else "",
            )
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

    private fun reanchorAuxTimesToReadingDay() {
        if (medicationTimeSet) {
            medicationTimeMillis =
                StoredDayTimeCodec.copyTimeToNewDayAnchor(medicationTimeMillis, editReadingTimeMillis)
        }
        if (activityTimeSet) {
            activityTimeMillis =
                StoredDayTimeCodec.copyTimeToNewDayAnchor(activityTimeMillis, editReadingTimeMillis)
        }
        updateMedicationTimeLabel()
        updateActivityTimeLabel()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val EXTRA_READING_ID = "extra_reading_id"

        fun createIntent(context: Context, readingId: Long): Intent {
            return Intent(context, EditReadingActivity::class.java).apply {
                putExtra(EXTRA_READING_ID, readingId)
            }
        }
    }
}
