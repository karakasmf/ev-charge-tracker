package com.evcharge.tracker.ui.vehicles

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.evcharge.tracker.data.Vehicle
import com.evcharge.tracker.ui.common.copyImageToInternalStorage
import com.evcharge.tracker.ui.common.createTempCameraUri
import com.evcharge.tracker.ui.common.deleteInternalImage
import com.evcharge.tracker.viewmodel.ChargingViewModel
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditVehicleScreen(
    viewModel: ChargingViewModel,
    vehicleId: Long?,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var existingId by rememberSaveable { mutableStateOf(0L) }
    var brand by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var nickname by rememberSaveable { mutableStateOf("") }
    var batteryCapacityText by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var originalPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var loaded by rememberSaveable { mutableStateOf(vehicleId == null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var sessionCountForVehicle by remember { mutableStateOf(0) }

    LaunchedEffect(vehicleId) {
        if (vehicleId != null && !loaded) {
            viewModel.getVehicleById(vehicleId)?.let { v ->
                existingId = v.id
                brand = v.brand
                model = v.model
                nickname = v.nickname
                batteryCapacityText = v.batteryCapacityKwh.toString()
                photoPath = v.photoPath
                originalPhotoPath = v.photoPath
            }
            loaded = true
        }
    }

    fun onNewPhotoPicked(sourceUri: Uri) {
        scope.launch {
            val newPath = copyImageToInternalStorage(context, sourceUri)
            if (newPath != null) {
                // Bu ekranda daha önce seçilip henüz kaydedilmemiş bir fotoğraf varsa
                // (orijinal kayıtlı fotoğraf değilse) onu sil, disk çöpe atılmasın.
                if (photoPath != null && photoPath != originalPhotoPath) {
                    deleteInternalImage(photoPath)
                }
                photoPath = newPath
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onNewPhotoPicked(uri) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) onNewPhotoPicked(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun handleCancelBack() {
        // Yeni seçilmiş ama henüz kaydedilmemiş bir fotoğraf varsa (orijinal kayıtlı
        // fotoğraftan farklıysa), dahili depolamaya kopyalanan o dosyayı öksüz bırakmadan sil.
        if (photoPath != originalPhotoPath) {
            deleteInternalImage(photoPath)
        }
        onDone()
    }

    BackHandler(onBack = ::handleCancelBack)

    val batteryCapacityKwh = batteryCapacityText.replace(',', '.').toDoubleOrNull()

    val errors = buildList {
        if (brand.isBlank()) add("Marka boş olamaz")
        if (model.isBlank()) add("Model boş olamaz")
        if (batteryCapacityKwh == null || batteryCapacityKwh <= 0) add("Batarya kapasitesi pozitif bir sayı olmalı")
    }
    val isValid = errors.isEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vehicleId == null) "Yeni Araç" else "Aracı Düzenle") },
                navigationIcon = {
                    IconButton(onClick = ::handleCancelBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (vehicleId != null) {
                        IconButton(onClick = {
                            scope.launch {
                                sessionCountForVehicle = viewModel.countSessionsForVehicle(vehicleId)
                                showDeleteConfirm = true
                            }
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Sil")
                        }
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
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoPath != null) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { launchCamera() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Kamera")
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Galeri")
                }
            }

            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("Marka") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = batteryCapacityText,
                onValueChange = { batteryCapacityText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text("Batarya kapasitesi (kWh)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Takma ad (opsiyonel, örn. plaka)") },
                modifier = Modifier.fillMaxWidth()
            )

            if (errors.isNotEmpty() && (brand.isNotBlank() || model.isNotBlank() || batteryCapacityText.isNotBlank())) {
                Column {
                    errors.forEach { error ->
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.saveVehicle(
                        Vehicle(
                            id = existingId,
                            brand = brand.trim(),
                            model = model.trim(),
                            batteryCapacityKwh = batteryCapacityKwh ?: 0.0,
                            nickname = nickname.trim(),
                            photoPath = photoPath
                        )
                    ) {
                        // Fotoğraf değiştirildiyse eski (artık kullanılmayan) dosyayı sil.
                        if (originalPhotoPath != null && originalPhotoPath != photoPath) {
                            deleteInternalImage(originalPhotoPath)
                        }
                        onDone()
                    }
                },
                enabled = isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kaydet")
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Aracı sil") },
            text = {
                Text(
                    if (sessionCountForVehicle > 0) {
                        "Bu araca ait $sessionCountForVehicle şarj kaydı da birlikte silinecek. Bu işlem geri alınamaz."
                    } else {
                        "Bu aracı silmek istediğinize emin misiniz?"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteVehicle(
                        Vehicle(
                            id = existingId,
                            brand = brand,
                            model = model,
                            batteryCapacityKwh = batteryCapacityKwh ?: 0.0,
                            nickname = nickname,
                            photoPath = photoPath
                        )
                    ) {
                        deleteInternalImage(photoPath)
                        if (originalPhotoPath != photoPath) deleteInternalImage(originalPhotoPath)
                        onDone()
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
