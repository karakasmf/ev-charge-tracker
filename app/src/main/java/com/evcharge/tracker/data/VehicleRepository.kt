package com.evcharge.tracker.data

import kotlinx.coroutines.flow.Flow

class VehicleRepository(private val dao: VehicleDao) {

    val allVehicles: Flow<List<Vehicle>> = dao.getAllVehicles()

    suspend fun getVehicleById(id: Long): Vehicle? = dao.getVehicleById(id)

    suspend fun saveVehicle(vehicle: Vehicle) {
        if (vehicle.id == 0L) {
            dao.upsert(vehicle)
        } else {
            dao.update(vehicle)
        }
    }

    suspend fun deleteVehicle(vehicle: Vehicle) = dao.delete(vehicle)

    /** Yeni bir araç ekler ve oluşturulan id'yi döndürür — CSV içe aktarımında eşleşmeyen araçlar için kullanılır. */
    suspend fun insertVehicle(vehicle: Vehicle): Long = dao.upsert(vehicle)

    suspend fun countSessionsForVehicle(vehicleId: Long): Int = dao.countSessionsForVehicle(vehicleId)
}
