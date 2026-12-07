package com.evcharge.tracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.evcharge.tracker.data.ChargingRepository
import com.evcharge.tracker.data.VehicleRepository

class ChargingViewModelFactory(
    private val repository: ChargingRepository,
    private val vehicleRepository: VehicleRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChargingViewModel::class.java)) {
            return ChargingViewModel(repository, vehicleRepository) as T
        }
        throw IllegalArgumentException("Bilinmeyen ViewModel sınıfı: ${modelClass.name}")
    }
}
