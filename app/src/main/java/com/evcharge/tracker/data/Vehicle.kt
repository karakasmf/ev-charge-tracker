package com.evcharge.tracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val brand: String,
    val model: String,
    val batteryCapacityKwh: Double,
    /** Opsiyonel takma ad (örn. plaka ya da "Eşimin arabası"). */
    val nickname: String = "",
    /** Uygulamanın kendi dahili depolamasına kopyalanmış fotoğrafın tam dosya yolu. */
    val photoPath: String? = null
) {
    val displayName: String
        get() = if (nickname.isNotBlank()) nickname else "$brand $model".trim()
}
