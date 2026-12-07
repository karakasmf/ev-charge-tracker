package com.evcharge.tracker.ui.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evcharge.tracker.stats.SessionWithStats
import com.evcharge.tracker.ui.common.formatDateTime
import com.evcharge.tracker.ui.common.formatDuration
import com.evcharge.tracker.ui.common.formatKm
import com.evcharge.tracker.ui.common.formatKw
import com.evcharge.tracker.ui.common.formatKwh
import com.evcharge.tracker.ui.common.formatKwhPerKm
import com.evcharge.tracker.ui.common.formatPricePerKwh
import com.evcharge.tracker.ui.common.formatTl
import com.evcharge.tracker.viewmodel.ChargingViewModel
import androidx.compose.runtime.collectAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    viewModel: ChargingViewModel,
    sessionId: Long,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val allSessions by viewModel.allSessionsWithStats.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val itemWithStats = allSessions.find { it.session.id == sessionId }
    val vehicleName = itemWithStats?.let { item -> vehicles.find { it.id == item.session.vehicleId }?.displayName }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Şarj Detayı") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Düzenle")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Sil")
                    }
                }
            )
        }
    ) { padding ->
        if (itemWithStats == null) {
            Row(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalArrangement = Arrangement.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        DetailContent(item = itemWithStats, vehicleName = vehicleName, modifier = Modifier.padding(padding))
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Şarj kaydını sil") },
            text = { Text("Bu kaydı silmek istediğinize emin misiniz? Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    itemWithStats?.let { item ->
                        viewModel.deleteSession(item.session) { onDeleted() }
                    }
                    showDeleteConfirm = false
                }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun DetailContent(item: SessionWithStats, vehicleName: String?, modifier: Modifier = Modifier) {
    val session = item.session
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            session.stationName.ifBlank { "İstasyon belirtilmedi" },
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            if (vehicleName != null) "${formatDateTime(session.timestampMillis)} · $vehicleName" else formatDateTime(session.timestampMillis),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailRow("Batarya", "%${session.startPercent} → %${session.endPercent} (+${session.percentCharged}%)")
                DetailRow("Şarj edilen enerji", formatKwh(session.energyKwh))
                DetailRow("Ödenen tutar", formatTl(session.costTl))
                DetailRow("Ödeme yöntemi", session.paymentMethod.label)
                HorizontalDivider()
                DetailRow("Birim fiyat", formatPricePerKwh(session.pricePerKwh), highlight = true)
                HorizontalDivider()
                DetailRow("Başlangıç menzili", formatKm(session.startRangeKm.toDouble()))
                DetailRow("Bitiş menzili", formatKm(session.endRangeKm.toDouble()))
                DetailRow("Kazanılan menzil", formatKm(session.rangeGainedKm.toDouble()))
                HorizontalDivider()
                DetailRow("Şarj tipi", session.chargingType.label)
                DetailRow("Cihaz gücü", formatKw(session.chargerPowerKw))
                DetailRow("Süre", formatDuration(session.durationMinutes))
                DetailRow("Ortalama güç", formatKw(session.averagePowerKw))
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Önceki şarjdan bu yana",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (item.kmSincePrevious != null && item.kwhPerKm != null) {
                    DetailRow("Kat edilen mesafe", formatKm(item.kmSincePrevious), onPrimary = true)
                    DetailRow("Tüketim", formatKwhPerKm(item.kwhPerKm), highlight = true, onPrimary = true)
                } else {
                    Text(
                        "Bu, ilk kayıt olduğu ya da önceki kaydın verisi eksik olduğu için hesaplanamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, highlight: Boolean = false, onPrimary: Boolean = false) {
    val baseColor = if (onPrimary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = baseColor)
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.primary.takeIf { !onPrimary } ?: baseColor else baseColor
        )
    }
}
