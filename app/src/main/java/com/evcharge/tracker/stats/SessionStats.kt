package com.evcharge.tracker.stats

import com.evcharge.tracker.data.ChargingSession

/**
 * Bir şarj oturumunu, kendisinden önceki oturuma göre türetilmiş
 * istatistiklerle birlikte taşır.
 */
data class SessionWithStats(
    val session: ChargingSession,
    /** Önceki oturumun bitiş menzili ile bu oturumun başlangıç menzili arasındaki fark. */
    val kmSincePrevious: Double?,
    /** Bu oturumda şarj edilen enerjinin, kmSincePrevious mesafesine bölünmesiyle bulunan tüketim. */
    val kwhPerKm: Double?
)

data class OverallStats(
    val sessionCount: Int,
    val totalEnergyKwh: Double,
    val totalCostTl: Double,
    val averagePricePerKwh: Double,
    val totalKmDriven: Double,
    val averageKwhPerKm: Double?,
    val averageKwhPer100Km: Double?
)

object SessionStatsCalculator {

    /**
     * [sessions] herhangi bir sırada ve birden çok araca ait olabilir. Hesaplama her zaman
     * araca (vehicleId) göre gruplanıp, her grup kendi içinde zamana göre sıralanarak yapılır —
     * böylece farklı araçların kayıtları birbirine karışıp yanlış km/kWh üretmez.
     * Dönen liste, girişteki sırayla ilgisiz olarak zamana göre artan sırada birleştirilir.
     */
    fun computeSessionStats(sessions: List<ChargingSession>): List<SessionWithStats> {
        return sessions
            .groupBy { it.vehicleId }
            .flatMap { (_, vehicleSessions) -> computeForSingleVehicle(vehicleSessions.sortedBy { it.timestampMillis }) }
            .sortedBy { it.session.timestampMillis }
    }

    private fun computeForSingleVehicle(sessions: List<ChargingSession>): List<SessionWithStats> {
        val result = mutableListOf<SessionWithStats>()
        for (index in sessions.indices) {
            val current = sessions[index]
            if (index == 0) {
                result.add(SessionWithStats(current, null, null))
                continue
            }
            val previous = sessions[index - 1]
            val diff = previous.endRangeKm - current.startRangeKm
            val kmSincePrevious = if (diff > 0) diff.toDouble() else null
            val kwhPerKm = if (kmSincePrevious != null && kmSincePrevious > 0) {
                current.energyKwh / kmSincePrevious
            } else {
                null
            }
            result.add(SessionWithStats(current, kmSincePrevious, kwhPerKm))
        }
        return result
    }

    fun computeOverallStats(sessions: List<ChargingSession>): OverallStats {
        val withStats = computeSessionStats(sessions)
        val totalEnergy = sessions.sumOf { it.energyKwh }
        val totalCost = sessions.sumOf { it.costTl }
        val avgPricePerKwh = if (totalEnergy > 0) totalCost / totalEnergy else 0.0

        val validTrips = withStats.filter { it.kmSincePrevious != null && it.kwhPerKm != null }
        val totalKm = validTrips.sumOf { it.kmSincePrevious!! }
        val totalTripEnergy = validTrips.sumOf { it.session.energyKwh }
        val avgKwhPerKm = if (totalKm > 0) totalTripEnergy / totalKm else null

        return OverallStats(
            sessionCount = sessions.size,
            totalEnergyKwh = totalEnergy,
            totalCostTl = totalCost,
            averagePricePerKwh = avgPricePerKwh,
            totalKmDriven = totalKm,
            averageKwhPerKm = avgKwhPerKm,
            averageKwhPer100Km = avgKwhPerKm?.times(100)
        )
    }
}
