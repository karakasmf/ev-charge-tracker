package com.evcharge.tracker.export

import com.evcharge.tracker.data.ChargingSession
import com.evcharge.tracker.data.Vehicle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private val fileDateFormatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    private val rowDateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    private val headers = listOf(
        "Tarih", "Arac", "Istasyon", "Sarj Tipi", "Odeme Yontemi",
        "Baslangic %", "Bitis %", "Enerji (kWh)", "Odeme (TL)", "Birim Fiyat (TL/kWh)",
        "Baslangic Menzili (km)", "Bitis Menzili (km)", "Kazanilan Menzil (km)",
        "Cihaz Gucu (kW)", "Sure (dk)"
    )

    fun buildCsv(sessions: List<ChargingSession>, vehicles: List<Vehicle>): String {
        val vehicleNames = vehicles.associateBy({ it.id }, { it.displayName })
        val sb = StringBuilder()
        // UTF-8 BOM: Excel (Windows), BOM olmadan UTF-8 CSV'deki Türkçe karakterleri
        // (İ, ş, ı, ğ vb.) çoğu zaman bozuk gösteriyor.
        sb.append(0xFEFF.toChar())
        sb.append(headers.joinToString(",") { escape(it) }).append("\n")
        sessions.sortedBy { it.timestampMillis }.forEach { s ->
            val row = listOf(
                rowDateFormatter.format(Date(s.timestampMillis)),
                vehicleNames[s.vehicleId] ?: "",
                s.stationName,
                s.chargingType.label,
                s.paymentMethod.label,
                s.startPercent.toString(),
                s.endPercent.toString(),
                formatPlain(s.energyKwh),
                formatPlain(s.costTl),
                formatPlain(s.pricePerKwh),
                s.startRangeKm.toString(),
                s.endRangeKm.toString(),
                s.rangeGainedKm.toString(),
                formatPlain(s.chargerPowerKw),
                s.durationMinutes.toString()
            )
            sb.append(row.joinToString(",") { escape(it) }).append("\n")
        }
        return sb.toString()
    }

    fun defaultFileName(): String = "ev_sarj_yedek_${fileDateFormatter.format(Date())}.csv"

    // CSV alanları virgülle ayrıldığı için ondalık sayılarda Türkçe (virgüllü) yerine
    // nokta ayraçlı format kullanılıyor — aksi halde sütunlar kayar.
    private fun formatPlain(value: Double): String = String.format(Locale.US, "%.2f", value)

    private fun escape(field: String): String {
        return if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            "\"${field.replace("\"", "\"\"")}\""
        } else {
            field
        }
    }
}
