package com.evcharge.tracker.data

import kotlinx.coroutines.flow.Flow

class ChargingRepository(private val dao: ChargingSessionDao) {

    val allSessionsAscending: Flow<List<ChargingSession>> = dao.getAllSessionsAscending()

    suspend fun getSessionById(id: Long): ChargingSession? = dao.getSessionById(id)

    suspend fun saveSession(session: ChargingSession) {
        if (session.id == 0L) {
            dao.upsert(session)
        } else {
            dao.update(session)
        }
    }

    suspend fun deleteSession(session: ChargingSession) = dao.delete(session)

    suspend fun deleteSessionsForVehicle(vehicleId: Long) = dao.deleteSessionsForVehicle(vehicleId)
}
