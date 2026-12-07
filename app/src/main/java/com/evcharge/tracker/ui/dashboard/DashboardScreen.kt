package com.evcharge.tracker.ui.dashboard

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evcharge.tracker.export.CsvExporter
import com.evcharge.tracker.stats.OverallStats
import com.evcharge.tracker.ui.common.buildShareIntentForText
import com.evcharge.tracker.ui.common.formatKm
import com.evcharge.tracker.ui.common.formatKwh
import com.evcharge.tracker.ui.common.formatKwhPer100Km
import com.evcharge.tracker.ui.common.formatPricePerKwh
import com.evcharge.tracker.ui.common.formatTl
import com.evcharge.tracker.ui.common.writeTextToUri
import com.evcharge.tracker.viewmodel.ChargingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: ChargingViewModel, onAddSession: () -> Unit) {
    val stats by viewModel.overallStats.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val selectedVehicleId by viewModel.selectedVehicleId.collectAsState()
    val allSessions by viewModel.allSessions.collectAsState()
    val context = LocalContext.current
    var settingsMenuExpanded by remember { mutableStateOf(false) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = CsvExporter.buildCsv(allSessions, vehicles)
            writeTextToUri(context, uri, csv)
            Toast.makeText(context, "Yedek kaydedildi", Toast.LENGTH_SHORT).show()
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) {
                viewModel.importCsv(text) { imported, skipped, duplicates ->
                    val message = buildString {
                        append("$imported kayıt içe aktarıldı")
                        if (duplicates > 0) append(", $duplicates kayıt zaten vardı")
                        if (skipped > 0) append(", $skipped satır okunamadı")
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Dosya okunamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ana Sayfa") },
                actions = {
                    Box {
                        IconButton(onClick = { settingsMenuExpanded = true }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Ayarlar")
                        }
                        DropdownMenu(
                            expanded = settingsMenuExpanded,
                            onDismissRequest = { settingsMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("İçe Aktar (CSV)") },
                                leadingIcon = { Icon(Icons.Filled.Upload, contentDescription = null) },
                                onClick = {
                                    settingsMenuExpanded = false
                                    importCsvLauncher.launch("*/*")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Dışa Aktar (Kaydet)") },
                                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                                onClick = {
                                    settingsMenuExpanded = false
                                    saveCsvLauncher.launch(CsvExporter.defaultFileName())
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Paylaş") },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                onClick = {
                                    settingsMenuExpanded = false
                                    val csv = CsvExporter.buildCsv(allSessions, vehicles)
                                    val intent = buildShareIntentForText(
                                        context, csv, CsvExporter.defaultFileName(), "text/csv"
                                    )
                                    context.startActivity(intent)
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddSession) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Yeni Şarj", modifier = Modifier.padding(start = 8.dp))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            if (vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedVehicleId == null,
                        onClick = { viewModel.selectVehicleFilter(null) },
                        label = { Text("Tümü") }
                    )
                    vehicles.forEach { vehicle ->
                        FilterChip(
                            selected = selectedVehicleId == vehicle.id,
                            onClick = { viewModel.selectVehicleFilter(vehicle.id) },
                            label = { Text(vehicle.displayName) }
                        )
                    }
                }
            }

            StatsGrid(stats = stats)

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun StatsGrid(stats: OverallStats) {
    val hasEnergyData = stats.totalEnergyKwh > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                label = "Toplam Şarj Sayısı",
                value = stats.sessionCount.toString(),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Ortalama Birim Fiyat",
                value = if (hasEnergyData) formatPricePerKwh(stats.averagePricePerKwh) else "—",
                modifier = Modifier.weight(1f)
            )
        }

        EnergyCostCard(energyKwh = stats.totalEnergyKwh, costTl = stats.totalCostTl)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                label = "Toplam Mesafe",
                value = formatKm(stats.totalKmDriven),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Ortalama Tüketim /100km",
                value = stats.averageKwhPer100Km?.let { formatKwhPer100Km(it) } ?: "—",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun EnergyCostCard(energyKwh: Double, costTl: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Toplam Enerji",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    formatKwh(energyKwh),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Column {
                Text(
                    "Toplam Ödeme",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    formatTl(costTl),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
