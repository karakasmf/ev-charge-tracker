package com.evcharge.tracker.export

import com.evcharge.tracker.data.ChargingType
import com.evcharge.tracker.data.PaymentMethod
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * [CsvExporter] ile üretilmiş CSV formatını geri okur. Sütun sırası [CsvExporter.buildCsv]
 * ile birebir eşleşmelidir. "Birim Fiyat" ve "Kazanılan Menzil" sütunları türetilmiş
 * değerler olduğu için okunmaz, göz ardı edilir.
 */
object CsvImporter {

    private val rowDateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private const val EXPECTED_COLUMN_COUNT = 15

    data class ParsedRow(
        val vehicleName: String,
        val timestampMillis: Long,
        val stationName: String,
        val chargingType: ChargingType,
        val paymentMethod: PaymentMethod,
        val startPercent: Int,
        val endPercent: Int,
        val energyKwh: Double,
        val costTl: Double,
        val startRangeKm: Int,
        val endRangeKm: Int,
        val chargerPowerKw: Double,
        val durationMinutes: Int
    )

    data class ParseResult(val rows: List<ParsedRow>, val skippedCount: Int)

    fun parse(csvText: String): ParseResult {
        val cleaned = if (csvText.isNotEmpty() && csvText[0] == 0xFEFF.toChar()) csvText.substring(1) else csvText
        val lines = cleaned.split("\r\n", "\n").filter { it.isNotBlank() }
        if (lines.size <= 1) return ParseResult(emptyList(), 0)

        val rows = mutableListOf<ParsedRow>()
        var skipped = 0
        for (line in lines.drop(1)) {
            val fields = parseCsvLine(line)
            if (fields.size < EXPECTED_COLUMN_COUNT) {
                skipped++
                continue
            }
            try {
                val timestamp = rowDateFormatter.parse(fields[0])?.time
                if (timestamp == null) {
                    skipped++
                    continue
                }
                rows.add(
                    ParsedRow(
                        vehicleName = fields[1].ifBlank { "Bilinmeyen Araç" },
                        timestampMillis = timestamp,
                        stationName = fields[2],
                        chargingType = ChargingType.entries.find { it.label == fields[3] } ?: ChargingType.AC,
                        paymentMethod = PaymentMethod.entries.find { it.label == fields[4] } ?: PaymentMethod.OTHER,
                        startPercent = fields[5].toIntOrNull() ?: 0,
                        endPercent = fields[6].toIntOrNull() ?: 0,
                        energyKwh = fields[7].toDoubleOrNull() ?: 0.0,
                        costTl = fields[8].toDoubleOrNull() ?: 0.0,
                        startRangeKm = fields[10].toIntOrNull() ?: 0,
                        endRangeKm = fields[11].toIntOrNull() ?: 0,
                        chargerPowerKw = fields[13].toDoubleOrNull() ?: 0.0,
                        durationMinutes = fields[14].toIntOrNull() ?: 0
                    )
                )
            } catch (e: Exception) {
                skipped++
            }
        }
        return ParseResult(rows, skipped)
    }

    private fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < line.length && line[i + 1] == '"') {
                            current.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        current.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }
}
