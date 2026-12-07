package com.evcharge.tracker.ui.common

import java.text.SimpleDateFormat
import java.util.Locale

private val dateFormatter = SimpleDateFormat("d MMM yyyy, HH:mm", Locale("tr", "TR"))

fun formatDateTime(millis: Long): String = dateFormatter.format(millis)

fun formatDecimal(value: Double, decimals: Int = 2): String =
    String.format(Locale("tr", "TR"), "%,.${decimals}f", value)

fun formatTl(value: Double): String = "${formatDecimal(value, 2)} ₺"

fun formatKwh(value: Double): String = "${formatDecimal(value, 2)} kWh"

fun formatKm(value: Double): String = "${formatDecimal(value, 0)} km"

fun formatPricePerKwh(value: Double): String = "${formatDecimal(value, 2)} ₺/kWh"

fun formatKwhPerKm(value: Double): String = "${formatDecimal(value, 3)} kWh/km"

fun formatKwhPer100Km(value: Double): String = "${formatDecimal(value, 1)} kWh/100km"

fun formatKw(value: Double): String = "${formatDecimal(value, 1)} kW"

fun formatDuration(minutes: Int): String {
    if (minutes < 60) return "$minutes dk"
    val hours = minutes / 60
    val remaining = minutes % 60
    return if (remaining == 0) "$hours sa" else "$hours sa $remaining dk"
}
