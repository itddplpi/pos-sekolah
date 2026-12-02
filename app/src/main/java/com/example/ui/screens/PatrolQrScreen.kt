package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.PatrolLog
import com.example.data.model.PatrolStatus
import com.example.data.model.SchoolCheckpoint
import com.example.data.model.SchoolCheckpoints
import com.example.data.model.UserProfile
import com.example.ui.components.PhotoAttachmentPicker
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusAlertRedBg
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.StatusSafeGreenBg
import com.example.util.ImageCompressionHelper
import com.example.util.QrBitmapGenerator
import com.example.viewmodel.UiState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatrolQrScreen(
    patrolLogsState: UiState<List<PatrolLog>>,
    userProfile: UserProfile?,
    isSubmitting: Boolean,
    onSubmitPatrol: (
        checkpointCode: String,
        checkpointName: String,
        status: PatrolStatus,
        chronology: String,
        photoBase64: String?,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var showScanner by remember { mutableStateOf(false) }
    var showQrDirectory by remember { mutableStateOf(false) }
    var activeCheckpoint by remember { mutableStateOf<SchoolCheckpoint?>(null) }
    var selectedStatus by remember { mutableStateOf(PatrolStatus.AMAN_TERKENDALI) }
    var chronology by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }
    var selectedLogDetail by remember { mutableStateOf<PatrolLog?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            showScanner = true
        } else {
            permissionDeniedMsg = "Izin kamera ditolak. Anda tetap dapat memilih titik lokasi terdaftar di bawah."
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Patroli Titik QR Sekolah",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Scan QR di titik pos untuk lapor Aman atau Ada Catatan ke Kepala GA.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    showScanner = !showScanner
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color(0xFF0C2434)
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("scan_qr_button")
                        ) {
                            Icon(
                                imageVector = if (showScanner) Icons.Rounded.Close else Icons.Rounded.QrCodeScanner,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (showScanner) "Tutup Kamera" else "Scan QR Sekarang",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FilledTonalButton(
                            onClick = { showQrDirectory = true },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("view_qr_codes_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "Lihat QR Titik")
                        }
                    }

                    if (!permissionDeniedMsg.isNullOrBlank()) {
                        Surface(
                            color = StatusAlertRedBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = permissionDeniedMsg ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusAlertRed,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = showScanner,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                QrScannerCameraCard(
                    onQrDetected = { raw ->
                        activeCheckpoint = SchoolCheckpoints.resolveCheckpoint(raw)
                        selectedStatus = PatrolStatus.AMAN_TERKENDALI
                        chronology = ""
                        photoBase64 = null
                        showScanner = false
                    },
                    onClose = { showScanner = false }
                )
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Atau Pilih Titik QR Sekolah:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SchoolCheckpoints.defaults.forEach { cp ->
                            val isSelected = activeCheckpoint?.code == cp.code
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        activeCheckpoint = cp
                                        selectedStatus = PatrolStatus.AMAN_TERKENDALI
                                        chronology = ""
                                        photoBase64 = null
                                        showScanner = false
                                    }
                                    .testTag("checkpoint_chip_${cp.code.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = cp.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = activeCheckpoint != null,
                enter = expandVertically(spring(dampingRatio = 0.78f)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                activeCheckpoint?.let { checkpoint ->
                    PatrolReportFormCard(
                        checkpoint = checkpoint,
                        selectedStatus = selectedStatus,
                        onSelectStatus = { selectedStatus = it },
                        chronology = chronology,
                        onChronologyChange = { chronology = it },
                        photoBase64 = photoBase64,
                        onPhotoChanged = { photoBase64 = it },
                        gaEmail = userProfile?.gaHeadEmail?.ifBlank { "kepala.ga@sekolahsmart.sch.id" }
                            ?: "kepala.ga@sekolahsmart.sch.id",
                        isSubmitting = isSubmitting,
                        onCancel = { activeCheckpoint = null },
                        onSubmit = {
                            onSubmitPatrol(
                                checkpoint.code,
                                checkpoint.name,
                                selectedStatus,
                                chronology,
                                photoBase64
                            ) {
                                activeCheckpoint = null
                                chronology = ""
                                photoBase64 = null
                                selectedStatus = PatrolStatus.AMAN_TERKENDALI
                            }
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = "Log Patroli Terbaru",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        when (patrolLogsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = StatusAlertRedBg,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = patrolLogsState.message,
                            color = StatusAlertRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val logs = patrolLogsState.data
                if (logs.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Belum ada laporan patroli QR hari ini",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Scan QR titik lokasi untuk memulai pencatatan keamanan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(logs.take(12), key = { it.id }) { log ->
                        PatrolLogCard(log = log, onClick = { selectedLogDetail = log })
                    }
                }
            }
        }
    }

    if (showQrDirectory) {
        QrCheckpointsDirectoryDialog(
            onDismiss = { showQrDirectory = false },
            onUseCheckpoint = { cp ->
                activeCheckpoint = cp
                showQrDirectory = false
            }
        )
    }

    selectedLogDetail?.let { detail ->
        PatrolDetailDialog(log = detail, onDismiss = { selectedLogDetail = null })
    }
}

@Composable
private fun QrScannerCameraCard(
    onQrDetected: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasDelivered by remember { mutableStateOf(false) }

    val cameraController = remember {
        LifecycleCameraController(context).apply {
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    DisposableEffect(lifecycleOwner) {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = BarcodeScanning.getClient(options)
        val executor = ContextCompat.getMainExecutor(context)

        cameraController.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(
                listOf(scanner),
                COORDINATE_SYSTEM_VIEW_REFERENCED,
                executor
            ) { result ->
                if (hasDelivered) return@MlKitAnalyzer
                val barcodes = result?.getValue(scanner)
                val firstCode = barcodes?.firstOrNull()?.rawValue
                if (!firstCode.isNullOrBlank()) {
                    hasDelivered = true
                    onQrDetected(firstCode)
                }
            }
        )
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            cameraController.unbind()
            scanner.close()
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        controller = cameraController
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Arahkan kamera ke QR Code lokasi patroli",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup kamera", tint = Color.White)
            }
        }
    }
}

@Composable
private fun PatrolReportFormCard(
    checkpoint: SchoolCheckpoint,
    selectedStatus: PatrolStatus,
    onSelectStatus: (PatrolStatus) -> Unit,
    chronology: String,
    onChronologyChange: (String) -> Unit,
    photoBase64: String?,
    onPhotoChanged: (String?) -> Unit,
    gaEmail: String,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onSubmit: () -> Unit
) {
    val safeBg by animateColorAsState(
        targetValue = if (selectedStatus == PatrolStatus.AMAN_TERKENDALI) StatusSafeGreenBg else MaterialTheme.colorScheme.surfaceVariant,
        label = "safeBg"
    )
    val alertBg by animateColorAsState(
        targetValue = if (selectedStatus == PatrolStatus.ADA_CATATAN) StatusAlertRedBg else MaterialTheme.colorScheme.surfaceVariant,
        label = "alertBg"
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = checkpoint.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Kode QR: ${checkpoint.code}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = "Batal titik ini")
                }
            }

            Text(
                text = "Bagaimana kondisi lokasi ini?",
                style = MaterialTheme.typography.titleSmall
            )

            // Radio Button Options: Aman Terkendali vs Ada Catatan
            Surface(
                color = safeBg,
                shape = MaterialTheme.shapes.medium,
                border = if (selectedStatus == PatrolStatus.AMAN_TERKENDALI) {
                    BorderStroke(2.dp, StatusSafeGreen)
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectStatus(PatrolStatus.AMAN_TERKENDALI) }
                    .testTag("radio_aman_terkendali")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedStatus == PatrolStatus.AMAN_TERKENDALI,
                        onClick = { onSelectStatus(PatrolStatus.AMAN_TERKENDALI) },
                        colors = RadioButtonDefaults.colors(selectedColor = StatusSafeGreen)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusSafeGreen
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Aman Terkendali",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusSafeGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Langsung kirim laporan tanpa catatan tambahan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                color = alertBg,
                shape = MaterialTheme.shapes.medium,
                border = if (selectedStatus == PatrolStatus.ADA_CATATAN) {
                    BorderStroke(2.dp, StatusAlertRed)
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectStatus(PatrolStatus.ADA_CATATAN) }
                    .testTag("radio_ada_catatan")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedStatus == PatrolStatus.ADA_CATATAN,
                        onClick = { onSelectStatus(PatrolStatus.ADA_CATATAN) },
                        colors = RadioButtonDefaults.colors(selectedColor = StatusAlertRed)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ReportProblem,
                        contentDescription = null,
                        tint = StatusAlertRed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Ada Catatan / Temuan",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusAlertRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Isi kronologi, foto bukti & notifikasi ke Email Kepala GA",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Conditional fields ONLY if "Ada Catatan" is selected
            AnimatedVisibility(
                visible = selectedStatus == PatrolStatus.ADA_CATATAN,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = chronology,
                        onValueChange = onChronologyChange,
                        label = { Text("Deskripsi Kronologi Kejadian *") },
                        placeholder = { Text("Contoh: Lampu gerbang timur padam, pagar samping belum terkunci...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("patrol_chronology_input")
                    )

                    PhotoAttachmentPicker(
                        label = "Foto Bukti Kondisi Lapangan (Kamera / Galeri)",
                        photoBase64 = photoBase64,
                        onPhotoChanged = onPhotoChanged
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Notifikasi real-time akan diteruskan ke Email Kepala GA ($gaEmail)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            val canSubmit = selectedStatus == PatrolStatus.AMAN_TERKENDALI || chronology.trim().length >= 3
            Button(
                onClick = onSubmit,
                enabled = canSubmit && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedStatus == PatrolStatus.AMAN_TERKENDALI) StatusSafeGreen else StatusAlertRed
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_patrol_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedStatus == PatrolStatus.AMAN_TERKENDALI) {
                            "Submit Laporan Aman Terkendali"
                        } else {
                            "Submit Catatan & Notif Kepala GA"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PatrolLogCard(
    log: PatrolLog,
    onClick: () -> Unit
) {
    val status = log.statusEnum()
    val isSafe = status == PatrolStatus.AMAN_TERKENDALI
    val dateStr = remember(log.createdAt) {
        val date = log.createdAt?.toDate() ?: Date()
        SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(date)
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (isSafe) StatusSafeGreenBg else StatusAlertRedBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSafe) Icons.Rounded.CheckCircle else Icons.Rounded.ReportProblem,
                        contentDescription = null,
                        tint = if (isSafe) StatusSafeGreen else StatusAlertRed
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.checkpointName,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (isSafe) "Aman Terkendali • ${log.reporterName}" else log.chronology,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isSafe) {
                    Text(
                        text = if (log.emailDispatched) "Email GA Terkirim" else "Siap Email GA",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (log.emailDispatched) StatusSafeGreen else StatusAlertRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PatrolDetailDialog(
    log: PatrolLog,
    onDismiss: () -> Unit
) {
    val bitmap = remember(log.photoBase64) {
        ImageCompressionHelper.decodeBase64ToImageBitmap(log.photoBase64)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(log.checkpointName, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Kode QR: ${log.checkpointCode}", style = MaterialTheme.typography.labelMedium)
                Text("Status: ${log.statusEnum().label}", style = MaterialTheme.typography.titleSmall)
                Text("Pelapor: ${log.reporterName}", style = MaterialTheme.typography.bodySmall)
                if (log.chronology.isNotBlank()) {
                    Text("Kronologi:\n${log.chronology}", style = MaterialTheme.typography.bodyMedium)
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Foto bukti patroli",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun QrCheckpointsDirectoryDialog(
    onDismiss: () -> Unit,
    onUseCheckpoint: (SchoolCheckpoint) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daftar QR Titik Lokasi Sekolah") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Tempel QR Code berikut di titik patroli sekolah atau ketuk 'Pilih Titik' untuk pengisian cepat:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SchoolCheckpoints.defaults.forEach { cp ->
                    val qrBmp = remember(cp.code) { QrBitmapGenerator.generateQrBitmap(cp.code, 220) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (qrBmp != null) {
                                Image(
                                    bitmap = qrBmp,
                                    contentDescription = "QR ${cp.name}",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cp.name, style = MaterialTheme.typography.titleSmall)
                                Text(cp.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            OutlinedButton(onClick = { onUseCheckpoint(cp) }) {
                                Text("Pilih")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
