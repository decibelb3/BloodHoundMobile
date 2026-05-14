package com.bloodhound.bloodpressure.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import com.bloodhound.bloodpressure.data.BloodPressureRepository

class ChartViewModel(
    repository: BloodPressureRepository,
) : ViewModel() {

    val readings = repository.allReadings.asLiveData()
}

class ChartViewModelFactory(
    private val repository: BloodPressureRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChartViewModel::class.java)) {
            return ChartViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
