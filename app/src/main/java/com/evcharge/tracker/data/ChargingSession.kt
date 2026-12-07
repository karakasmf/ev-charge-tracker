package com.evcharge.tracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tek bir şarj oturumunu temsil eder.
 *
 * [startRangeKm] ve [endRangeKm] kullanıcı tarafından doğrudan girilir (göstergeden okunur).
 * Bir sonraki oturumun km/kWh hesaplaması, AYNI ARACIN bir önceki oturumundaki [endRangeKm]
 * değeri ile bu oturumun [startRangeKm] değeri arasındaki farktan türetilir
 * (bkz. SessionStatsCalculator — hesap araca göre gruplanarak yapılır).
 */
@Entity(
    tableName = "charging_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class ChargingSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val timestampMillis: Long,
    val stationName: String,
    val startPercent: Int,
    val endPercent: Int,
    val energyKwh: Double,
    val costTl: Double,
    val startRangeKm: Int,
    val endRangeKm: Int,
    val chargingType: ChargingType,
    /** Şarj cihazının nominal gücü (kW). */
    val chargerPowerKw: Double,
    val durationMinutes: Int,
    val paymentMethod: PaymentMethod
) {
    val pricePerKwh: Double
        get() = if (energyKwh > 0) costTl / energyKwh else 0.0

    val percentCharged: Int
        get() = endPercent - startPercent

    val rangeGainedKm: Int
        get() = endRangeKm - startRangeKm

    /** Şarj süresi boyunca gerçekleşen ortalama güç (kW) — chargerPowerKw'nin nominal değeriyle karşılaştırmak için. */
    val averagePowerKw: Double
        get() = if (durationMinutes > 0) energyKwh / (durationMinutes / 60.0) else 0.0
}
