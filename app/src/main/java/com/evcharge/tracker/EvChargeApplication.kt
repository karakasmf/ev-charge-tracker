package com.evcharge.tracker

import android.app.Application
import com.evcharge.tracker.data.AppDatabase
import com.evcharge.tracker.data.ChargingRepository
import com.evcharge.tracker.data.VehicleRepository

class EvChargeApplication : Application() {
    val repository: ChargingRepository by lazy {
        ChargingRepository(AppDatabase.getInstance(this).chargingSessionDao())
    }
    val vehicleRepository: VehicleRepository by lazy {
        VehicleRepository(AppDatabase.getInstance(this).vehicleDao())
    }
}
