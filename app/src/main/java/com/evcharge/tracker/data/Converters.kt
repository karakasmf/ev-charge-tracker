package com.evcharge.tracker.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromChargingType(value: ChargingType): String = value.name

    @TypeConverter
    fun toChargingType(value: String): ChargingType = ChargingType.valueOf(value)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod = PaymentMethod.valueOf(value)
}
