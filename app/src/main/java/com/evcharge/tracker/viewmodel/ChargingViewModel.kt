package com.evcharge.tracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evcharge.tracker.data.ChargingRepository
import com.evcharge.tracker.data.ChargingSession
import com.evcharge.tracker.data.Vehicle
import com.evcharge.tracker.data.VehicleRepository
import com.evcharge.tracker.export.CsvImporter
import com.evcharge.tracker.stats.OverallStats
import com.evcharge.tracker.stats.SessionStatsCalculator
import com.evcharge.tracker.stats.SessionWithStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChargingViewModel(
    private val repository: ChargingRepository,
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    val vehicles: StateFlow<List<Vehicle>> =
        vehicleRepository.allVehicles
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedVehicleId = MutableStateFlow<Long?>(null)
    /** null = tüm araçlar; belirli bir id ise sadece o araca ait kayıtlar gösterilir. */
    val selectedVehicleId: StateFlow<Long?> = _selectedVehicleId.asStateFlow()

    fun selectVehicleFilter(vehicleId: Long?) {
        _selectedVehicleId.value = vehicleId
    }

    private val filteredSessionsAscending =
        combine(repository.allSessionsAscending, _selectedVehicleId) { sessions, vehicleId ->
            if (vehicleId == null) sessions else sessions.filter { it.vehicleId == vehicleId }
        }

    /** Eskiden yeniye türetilmiş istatistiklerle birlikte tüm oturumlar (seçili araç filtresine göre). */
    val sessionsWithStats: StateFlow<List<SessionWithStats>> =
        filteredSessionsAscending
            .map { SessionStatsCalculator.computeSessionStats(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** En yeniden en eskiye, liste ekranında gösterim için. */
    val sessionsNewestFirst: StateFlow<List<SessionWithStats>> =
        sessionsWithStats
            .map { it.asReversed() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Araç filtresinden bağımsız, tüm oturumlar — CSV dışa aktarma için. */
    val allSessions: StateFlow<List<ChargingSession>> =
        repository.allSessionsAscending
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Araç filtresinden bağımsız, istatistikleriyle birlikte tüm oturumlar. Şarj detay ekranı
     * bunu kullanır — aksi halde kullanıcı bir araca filtrelenmişken başka bir aracın
     * oturum detayını açık tutuyorsa, filtre listede olmayan kayıtları gösteremeyip
     * ekranda sonsuz yüklenmede kalabilirdi.
     */
    val allSessionsWithStats: StateFlow<List<SessionWithStats>> =
        repository.allSessionsAscending
            .map { SessionStatsCalculator.computeSessionStats(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Daha önce girilmiş, boş olmayan istasyon adlarının tekilleştirilmiş listesi (öneri/dropdown için). */
    val knownStationNames: StateFlow<List<String>> =
        allSessions
            .map { sessions -> sessions.map { it.stationName }.filter { it.isNotBlank() }.distinct().sorted() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overallStats: StateFlow<OverallStats> =
        filteredSessionsAscending
            .map { SessionStatsCalculator.computeOverallStats(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                OverallStats(0, 0.0, 0.0, 0.0, 0.0, null, null)
            )

    fun saveSession(session: ChargingSession, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveSession(session)
            onSaved()
        }
    }

    fun deleteSession(session: ChargingSession, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSession(session)
            onDeleted()
        }
    }

    suspend fun getSessionById(id: Long): ChargingSession? = repository.getSessionById(id)

    fun saveVehicle(vehicle: Vehicle, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            vehicleRepository.saveVehicle(vehicle)
            onSaved()
        }
    }

    fun deleteVehicle(vehicle: Vehicle, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            // Room'un yabancı anahtar CASCADE davranışına güvenmek yerine, ilişkili
            // şarj kayıtlarını burada açıkça siliyoruz — böylece garantili tutarlı olur.
            repository.deleteSessionsForVehicle(vehicle.id)
            vehicleRepository.deleteVehicle(vehicle)
            if (_selectedVehicleId.value == vehicle.id) {
                _selectedVehicleId.value = null
            }
            onDeleted()
        }
    }

    suspend fun getVehicleById(id: Long): Vehicle? = vehicleRepository.getVehicleById(id)

    suspend fun countSessionsForVehicle(id: Long): Int = vehicleRepository.countSessionsForVehicle(id)

    /**
     * [csvText]'i ayrıştırıp şarj kayıtlarını veritabanına ekler. CSV'de geçen ama mevcut
     * araç listesinde adı eşleşmeyen araçlar (marka/model/takma ad karşılaştırması, büyük/küçük
     * harf duyarsız) otomatik olarak yeni bir araç olarak oluşturulur.
     * Aynı yedek ikinci kez içe aktarılırsa kayıtlar çoğalmasın diye, aynı araca ait ve
     * tarih, enerji ve ödeme tutarı aynı olan oturumlar mükerrer sayılıp atlanır.
     * [onFinished] içe aktarılan, atlanan (bozuk/eksik) ve mükerrer satır sayılarıyla çağrılır.
     */
    fun importCsv(
        csvText: String,
        onFinished: (importedCount: Int, skippedCount: Int, duplicateCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            val parseResult = CsvImporter.parse(csvText)
            val existingVehicles = vehicleRepository.allVehicles.first()
            // CSV'de tarih dakika hassasiyetinde, enerji/ödeme 2 ondalıkla yazıldığı için
            // karşılaştırma da dakika ve 0,01 düzeyinde yapılır.
            fun sessionKey(vehicleId: Long, timestampMillis: Long, energyKwh: Double, costTl: Double) =
                listOf(vehicleId, timestampMillis / 60_000L, Math.round(energyKwh * 100), Math.round(costTl * 100))
            val existingKeys = repository.allSessionsAscending.first()
                .map { sessionKey(it.vehicleId, it.timestampMillis, it.energyKwh, it.costTl) }
                .toMutableSet()
            val vehicleIdByName = existingVehicles
                .associateBy({ it.displayName.trim().lowercase() }, { it.id })
                .toMutableMap()

            var imported = 0
            var duplicates = 0
            for (row in parseResult.rows) {
                val key = row.vehicleName.trim().lowercase()
                val vehicleId = vehicleIdByName[key] ?: run {
                    val newId = vehicleRepository.insertVehicle(
                        Vehicle(
                            brand = row.vehicleName,
                            model = "",
                            batteryCapacityKwh = 0.0,
                            nickname = row.vehicleName
                        )
                    )
                    vehicleIdByName[key] = newId
                    newId
                }
                val rowKey = sessionKey(vehicleId, row.timestampMillis, row.energyKwh, row.costTl)
                if (!existingKeys.add(rowKey)) {
                    duplicates++
                    continue
                }
                repository.saveSession(
                    ChargingSession(
                        id = 0,
                        vehicleId = vehicleId,
                        timestampMillis = row.timestampMillis,
                        stationName = row.stationName,
                        startPercent = row.startPercent,
                        endPercent = row.endPercent,
                        energyKwh = row.energyKwh,
                        costTl = row.costTl,
                        startRangeKm = row.startRangeKm,
                        endRangeKm = row.endRangeKm,
                        chargingType = row.chargingType,
                        chargerPowerKw = row.chargerPowerKw,
                        durationMinutes = row.durationMinutes,
                        paymentMethod = row.paymentMethod
                    )
                )
                imported++
            }
            onFinished(imported, parseResult.skippedCount, duplicates)
        }
    }
}
