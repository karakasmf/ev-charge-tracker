package com.evcharge.tracker.ui.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evcharge.tracker.data.ChargingSession
import com.evcharge.tracker.stats.SessionWithStats
import com.evcharge.tracker.ui.common.formatDateTime
import com.evcharge.tracker.ui.common.formatDuration
import com.evcharge.tracker.ui.common.formatKm
import com.evcharge.tracker.ui.common.formatKw
import com.evcharge.tracker.ui.common.formatKwh
import com.evcharge.tracker.ui.common.formatKwhPerKm
import com.evcharge.tracker.ui.common.formatTl
import com.evcharge.tracker.viewmodel.ChargingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionListScreen(
    viewModel: ChargingViewModel,
    onAddSession: () -> Unit,
    onSessionClick: (Long) -> Unit
) {
    val sessions by viewModel.sessionsNewestFirst.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val selectedVehicleId by viewModel.selectedVehicleId.collectAsState()
    val vehicleNames = remember(vehicles) { vehicles.associateBy({ it.id }, { it.displayName }) }
    var sessionPendingDelete by remember { mutableStateOf<ChargingSession?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Şarjlarım") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddSession) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text("Yeni Şarj", modifier = Modifier.padding(start = 8.dp))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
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

            if (sessions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Henüz şarj kaydı yok.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(sessions, key = { it.session.id }) { item ->
                    SwipeToDeleteRow(onSwipeToDelete = { sessionPendingDelete = item.session }) {
                        SessionRow(
                            item = item,
                            vehicleName = vehicleNames[item.session.vehicleId],
                            onClick = { onSessionClick(item.session.id) }
                        )
                    }
                }
            }
        }
    }

    val sessionToDelete = sessionPendingDelete
    if (sessionToDelete != null) {
        AlertDialog(
            onDismissRequest = { sessionPendingDelete = null },
            title = { Text("Şarj kaydını sil") },
            text = { Text("Bu kaydı silmek istediğinize emin misiniz? Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSession(sessionToDelete)
                    sessionPendingDelete = null
                }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { sessionPendingDelete = null }) { Text("Vazgeç") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(onSwipeToDelete: () -> Unit, content: @Composable () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                onSwipeToDelete()
            }
            false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        content()
    }
}

@Composable
private fun SessionRow(item: SessionWithStats, vehicleName: String?, onClick: () -> Unit) {
    val session = item.session
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    session.stationName.ifBlank { "İstasyon belirtilmedi" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(formatTl(session.costTl), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                if (vehicleName != null) "${formatDateTime(session.timestampMillis)} · $vehicleName" else formatDateTime(session.timestampMillis),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Chip("%${session.startPercent} → %${session.endPercent}")
                Chip(formatKwh(session.energyKwh))
                Chip("+${session.rangeGainedKm} km")
                Chip(session.chargingType.label)
                Chip("${formatKw(session.chargerPowerKw)} · ${formatDuration(session.durationMinutes)}")
            }
            if (item.kmSincePrevious != null && item.kwhPerKm != null) {
                Text(
                    "Önceki şarjdan bu yana ${formatKm(item.kmSincePrevious)} · ${formatKwhPerKm(item.kwhPerKm)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Box(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
