package com.bloodhound.bloodpressure.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.bloodhound.bloodpressure.data.BloodPressureReading
import com.bloodhound.bloodpressure.data.BloodPressureRepository
import com.bloodhound.bloodpressure.validation.BloodPressureInputValidator
import kotlinx.coroutines.launch

class EditReadingViewModel(
    private val readingId: Long,
    private val repository: BloodPressureRepository,
) : ViewModel() {

    val reading: LiveData<BloodPressureReading?> =
        repository.readingById(readingId).asLiveData()

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _saveSucceeded = MutableLiveData<Unit?>()
    val saveSucceeded: LiveData<Unit?> = _saveSucceeded

    fun consumeSaveSucceeded() {
        _saveSucceeded.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun saveEdits(
        systolicText: String,
        diastolicText: String,
        heartRateText: String,
        recordedAtMillis: Long,
        medicationTiming: String,
        activityTiming: String,
    ) {
        val systolic = systolicText.trim().toIntOrNull()
        val diastolic = diastolicText.trim().toIntOrNull()
        if (systolicText.isBlank() || diastolicText.isBlank()) {
            _errorMessage.value = "Please enter both systolic and diastolic values."
            return
        }
        val bpError = BloodPressureInputValidator.validateSystolicDiastolic(systolic, diastolic)
        if (bpError != null) {
            _errorMessage.value = bpError
            return
        }
        val hrError = BloodPressureInputValidator.validateHeartRateText(heartRateText)
        if (hrError != null) {
            _errorMessage.value = hrError
            return
        }

        viewModelScope.launch {
            val current = repository.getReadingOnce(readingId)
            if (current == null) {
                _errorMessage.postValue("Reading is not available.")
                return@launch
            }
            val updated = current.copy(
                systolic = systolic!!,
                diastolic = diastolic!!,
                recordedAtMillis = recordedAtMillis,
                heartRate = BloodPressureInputValidator.parseHeartRateOrNull(heartRateText),
                timeOfDay = "",
                medicationTiming = medicationTiming,
                activityTiming = activityTiming,
            )
            repository.updateReading(updated)
            _errorMessage.postValue(null)
            _saveSucceeded.postValue(Unit)
        }
    }
}

class EditReadingViewModelFactory(
    private val readingId: Long,
    private val repository: BloodPressureRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditReadingViewModel::class.java)) {
            return EditReadingViewModel(readingId, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
