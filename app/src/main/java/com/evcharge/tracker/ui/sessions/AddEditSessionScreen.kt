package com.evcharge.tracker.ui.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evcharge.tracker.data.ChargingSession
import com.evcharge.tracker.data.ChargingType
import com.evcharge.tracker.data.PaymentMethod
import com.evcharge.tracker.ui.common.DateTimePickerDialog
import com.evcharge.tracker.ui.common.formatDateTime
import com.evcharge.tracker.ui.common.formatPricePerKwh
import com.evcharge.tracker.viewmodel.ChargingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSessionScreen(
    viewModel: ChargingViewModel,
    sessionId: Long?,
    onDone: () -> Unit,
    onNavigateToAddVehicle: () -> Unit = {}
) {
    val vehicles by viewModel.vehicles.collectAsState()
    val knownStations by viewModel.knownStationNames.collectAsState()

    if (vehicles.isEmpty()) {
        EmptyVehicleState(onAddVehicle = onNavigateToAddVehicle, onBack = onDone)
        return
    }

    var existingId by rememberSaveable { mutableStateOf(0L) }
    var selectedVehicleId by rememberSaveable { mutableStateOf(vehicles.first().id) }
    var timestampMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var stationName by rememberSaveable { mutableStateOf("") }
    var chargingType by rememberSaveable { mutableStateOf(ChargingType.AC) }
    var paymentMethod by rememberSaveable { mutableStateOf(PaymentMethod.CREDIT_CARD) }
    var startPercentText by rememberSaveable { mutableStateOf("") }
    var endPercentText by rememberSaveable { mutableStateOf("") }
    var energyKwhText by rememberSaveable { mutableStateOf("") }
    var costTlText by rememberSaveable { mutableStateOf("") }
    var startRangeKmText by rememberSaveable { mutableStateOf("") }
    var endRangeKmText by rememberSaveable { mutableStateOf("") }
    var chargerPowerText by rememberSaveable { mutableStateOf("") }
    var durationText by rememberSaveable { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var loaded by rememberSaveable { mutableStateOf(sessionId == null) }

    LaunchedEffect(sessionId) {
        if (sessionId != null && !loaded) {
            viewModel.getSessionById(sessionId)?.let { s ->
                existingId = s.id
                selectedVehicleId = s.vehicleId
                timestampMillis = s.timestampMillis
                stationName = s.stationName
                chargingType = s.chargingType
                paymentMethod = s.paymentMethod
                startPercentText = s.startPercent.toString()
                endPercentText = s.endPercent.toString()
                energyKwhText = s.energyKwh.toString()
                costTlText = s.costTl.toString()
                startRangeKmText = s.startRangeKm.toString()
                endRangeKmText = s.endRangeKm.toString()
                chargerPowerText = s.chargerPowerKw.toString()
                durationText = s.durationMinutes.toString()
            }
            loaded = true
        }
    }

    val startPercent = startPercentText.toIntOrNull()
    val endPercent = endPercentText.toIntOrNull()
    val energyKwh = energyKwhText.replace(',', '.').toDoubleOrNull()
    val costTl = costTlText.replace(',', '.').toDoubleOrNull()
    val startRangeKm = startRangeKmText.toIntOrNull()
    val endRangeKm = endRangeKmText.toIntOrNull()
    val chargerPowerKw = chargerPowerText.replace(',', '.').toDoubleOrNull()
    val durationMinutes = durationText.toIntOrNull()

    val errors = buildList {
        if (startPercent == null || startPercent !in 0..100) add("Başlangıç yüzdesi 0-100 arasında olmalı")
        if (endPercent == null || endPercent !in 0..100) add("Bitiş yüzdesi 0-100 arasında olmalı")
        if (startPercent != null && endPercent != null && endPercent <= startPercent) {
            add("Bitiş yüzdesi başlangıçtan büyük olmalı")
        }
        if (energyKwh == null || energyKwh <= 0) add("Enerji (kWh) pozitif bir sayı olmalı")
        if (costTl == null || costTl < 0) add("Ödeme (₺) geçerli bir sayı olmalı")
        if (startRangeKm == null || startRangeKm < 0) add("Başlangıç menzili (km) geçerli bir sayı olmalı")
        if (endRangeKm == null || endRangeKm < 0) add("Bitiş menzili (km) geçerli bir sayı olmalı")
        if (startRangeKm != null && endRangeKm != null && endRangeKm <= startRangeKm) {
            add("Bitiş menzili başlangıçtan büyük olmalı")
        }
        if (chargerPowerKw == null || chargerPowerKw <= 0) add("Cihaz gücü (kW) pozitif bir sayı olmalı")
        if (durationMinutes == null || durationMinutes <= 0) add("Şarj süresi (dk) pozitif bir sayı olmalı")
    }
    val isValid = errors.isEmpty()

    val livePricePerKwh = if (energyKwh != null && energyKwh > 0 && costTl != null) costTl / energyKwh else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (sessionId == null) "Yeni Şarj" else "Şarjı Düzenle") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Tarih ve saat", style = MaterialTheme.typography.labelSmall)
                        Text(formatDateTime(timestampMillis), style = MaterialTheme.typography.bodyLarge)
                    }
                    TextButton(onClick = { showDatePicker = true }) {
                        Text("Değiştir")
                    }
                }
            }

            var vehicleExpanded by remember { mutableStateOf(false) }
            val selectedVehicle = vehicles.find { it.id == selectedVehicleId } ?: vehicles.first()
            ExposedDropdownMenuBox(
                expanded = vehicleExpanded,
                onExpandedChange = { vehicleExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedVehicle.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Araç") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                DropdownMenu(
                    expanded = vehicleExpanded,
                    onDismissRequest = { vehicleExpanded = false },
                    modifier = Modifier.exposedDropdownSize()
                ) {
                    vehicles.forEach { vehicle ->
                        DropdownMenuItem(
                            text = { Text(vehicle.displayName) },
                            onClick = {
                                selectedVehicleId = vehicle.id
                                vehicleExpanded = false
                            }
                        )
                    }
                }
            }

            var stationExpanded by remember { mutableStateOf(false) }
            val filteredStations = remember(stationName, knownStations) {
                if (stationName.isBlank()) knownStations
                else knownStations.filter { it.contains(stationName, ignoreCase = true) && it != stationName }
            }
            ExposedDropdownMenuBox(
                expanded = stationExpanded && filteredStations.isNotEmpty(),
                onExpandedChange = { stationExpanded = it }
            ) {
                OutlinedTextField(
                    value = stationName,
                    onValueChange = {
                        stationName = it
                        stationExpanded = true
                    },
                    label = { Text("İstasyon / konum (opsiyonel)") },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth()
                )
                if (filteredStations.isNotEmpty()) {
                    DropdownMenu(
                        expanded = stationExpanded,
                        onDismissRequest = { stationExpanded = false },
                        modifier = Modifier.exposedDropdownSize()
                    ) {
                        filteredStations.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    stationName = name
                                    stationExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Şarj tipi", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChargingType.entries.forEach { type ->
                        FilterChip(
                            selected = chargingType == type,
                            onClick = { chargingType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
            }

            var paymentExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = paymentExpanded,
                onExpandedChange = { paymentExpanded = it }
            ) {
                OutlinedTextField(
                    value = paymentMethod.label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ödeme yöntemi") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                DropdownMenu(
                    expanded = paymentExpanded,
                    onDismissRequest = { paymentExpanded = false },
                    modifier = Modifier.exposedDropdownSize()
                ) {
                    PaymentMethod.entries.forEach { method ->
                        DropdownMenuItem(
                            text = { Text(method.label) },
                            onClick = {
                                paymentMethod = method
                                paymentExpanded = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = startPercentText,
                    onValueChange = { startPercentText = it.filter(Char::isDigit) },
                    label = { Text("Başlangıç %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endPercentText,
                    onValueChange = { endPercentText = it.filter(Char::isDigit) },
                    label = { Text("Bitiş %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = startRangeKmText,
                    onValueChange = { startRangeKmText = it.filter(Char::isDigit) },
                    label = { Text("Başlangıç menzili (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endRangeKmText,
                    onValueChange = { endRangeKmText = it.filter(Char::isDigit) },
                    label = { Text("Bitiş menzili (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = energyKwhText,
                    onValueChange = { energyKwhText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Enerji (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costTlText,
                    onValueChange = { costTlText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Ödeme (₺)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = chargerPowerText,
                    onValueChange = { chargerPowerText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Cihaz gücü (kW)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Süre (dk)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            if (livePricePerKwh != null) {
                Text(
                    "Birim fiyat: ${formatPricePerKwh(livePricePerKwh)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (errors.isNotEmpty() && (startPercentText.isNotBlank() || endPercentText.isNotBlank() ||
                    energyKwhText.isNotBlank() || costTlText.isNotBlank() ||
                    startRangeKmText.isNotBlank() || endRangeKmText.isNotBlank() ||
                    chargerPowerText.isNotBlank() || durationText.isNotBlank())
            ) {
                Column {
                    errors.forEach { error ->
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.saveSession(
                        ChargingSession(
                            id = existingId,
                            vehicleId = selectedVehicleId,
                            timestampMillis = timestampMillis,
                            stationName = stationName.trim(),
                            startPercent = startPercent ?: 0,
                            endPercent = endPercent ?: 0,
                            energyKwh = energyKwh ?: 0.0,
                            costTl = costTl ?: 0.0,
                            startRangeKm = startRangeKm ?: 0,
                            endRangeKm = endRangeKm ?: 0,
                            chargingType = chargingType,
                            chargerPowerKw = chargerPowerKw ?: 0.0,
                            durationMinutes = durationMinutes ?: 0,
                            paymentMethod = paymentMethod
                        )
                    ) { onDone() }
                },
                enabled = isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }
        }
    }

    if (showDatePicker) {
        DateTimePickerDialog(
            initialMillis = timestampMillis,
            onConfirm = {
                timestampMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun EmptyVehicleState(onAddVehicle: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Şarj kaydı girebilmek için önce bir araç eklemelisin.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onAddVehicle, modifier = Modifier.padding(top = 16.dp)) {
            Text("Araç Ekle")
        }
        TextButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
            Text("Geri")
        }
    }
}
