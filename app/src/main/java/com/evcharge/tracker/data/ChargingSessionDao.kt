package com.evcharge.tracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChargingSessionDao {

    @Query("SELECT * FROM charging_sessions ORDER BY timestampMillis ASC")
    fun getAllSessionsAscending(): Flow<List<ChargingSession>>

    @Query("SELECT * FROM charging_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): ChargingSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ChargingSession): Long

    @Update
    suspend fun update(session: ChargingSession)

    @Delete
    suspend fun delete(session: ChargingSession)

    @Query("DELETE FROM charging_sessions WHERE vehicleId = :vehicleId")
    suspend fun deleteSessionsForVehicle(vehicleId: Long)
}
