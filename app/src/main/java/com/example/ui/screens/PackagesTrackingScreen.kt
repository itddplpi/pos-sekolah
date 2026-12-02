package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.PackageRecord
import com.example.data.model.PackageStatus
import com.example.data.model.StaffRole
import com.example.data.model.UserProfile
import com.example.ui.components.PhotoAttachmentPicker
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusAlertRedBg
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingAmberBg
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.StatusSafeGreenBg
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalDispatchers
import com.example.util.ImageCompressionHelper
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PackageFilter(val label: String) {
    ALL("Semua"),
    AT_POST("Di Pos Satpam"),
    PICKED_UP("Sudah Diambil")
}

@Composable
fun PackagesTrackingScreen(
    packagesState: UiState<List<PackageRecord>>,
    activeRole: StaffRole,
    userProfile: UserProfile?,
    isSubmitting: Boolean,
    onHandoverPackage: (PackageRecord, String, String?, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(PackageFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var handoverTarget by remember { mutableStateOf<PackageRecord?>(null) }
    var photoPreviewPkg by remember { mutableStateOf<PackageRecord?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header & Filters
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Tracking Paket Pos Satpam",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (activeRole.canMonitorPackages()) {
                                "Monitoring aktif untuk ${activeRole.label}"
                            } else {
                                "Status real-time paket masuk & serah terima"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari penerima, kurir, atau pengambil...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("package_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PackageFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("package_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        when (packagesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    Surface(color = StatusAlertRedBg, shape = MaterialTheme.shapes.medium) {
                        Text(
                            text = packagesState.message,
                            color = StatusAlertRed,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val filtered = remember(packagesState.data, filter, searchQuery) {
                    packagesState.data.filter { pkg ->
                        val matchesStatus = when (filter) {
                            PackageFilter.ALL -> true
                            PackageFilter.AT_POST -> pkg.statusEnum() == PackageStatus.DI_POS_SATPAM
                            PackageFilter.PICKED_UP -> pkg.statusEnum() == PackageStatus.SUDAH_DIAMBIL
                        }
                        val q = searchQuery.trim().lowercase()
                        val matchesQuery = q.isBlank() ||
                            pkg.recipientName.lowercase().contains(q) ||
                            pkg.senderFrom.lowercase().contains(q) ||
                            pkg.pickedUpBy.lowercase().contains(q)
                        matchesStatus && matchesQuery
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Belum ada data paket", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Paket yang diinput di menu Pos Input akan muncul otomatis di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { pkg ->
                            PackageTrackingCard(
                                pkg = pkg,
                                onHandoverClick = { handoverTarget = pkg },
                                onRemindWaClick = {
                                    val msg = "📦 *Pengingat Paket di Pos Satpam*\nUntuk: *${pkg.recipientName}*\nDari: ${pkg.senderFrom}\nPaket masih menunggu diambil di Pos Satpam."
                                    if (pkg.recipientWa.isNotBlank()) {
                                        ExternalDispatchers.launchWhatsAppDirect(context, pkg.recipientWa, msg)
                                    } else {
                                        ExternalDispatchers.launchWhatsAppGroup(
                                            context,
                                            userProfile?.waGroupInviteUrl ?: "",
                                            msg
                                        )
                                    }
                                },
                                onViewPhotoClick = { photoPreviewPkg = pkg }
                            )
                        }
                    }
                }
            }
        }
    }

    handoverTarget?.let { pkg ->
        HandoverPackageDialog(
            pkg = pkg,
            isSubmitting = isSubmitting,
            onDismiss = { handoverTarget = null },
            onConfirm = { pickedBy, photo ->
                onHandoverPackage(pkg, pickedBy, photo) {
                    handoverTarget = null
                }
            }
        )
    }

    photoPreviewPkg?.let { pkg ->
        val bmp = remember(pkg.handoverPhotoBase64) {
            ImageCompressionHelper.decodeBase64ToImageBitmap(pkg.handoverPhotoBase64)
        }
        AlertDialog(
            onDismissRequest = { photoPreviewPkg = null },
            title = { Text("Bukti Serah Terima Paket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Untuk: ${pkg.recipientName}", style = MaterialTheme.typography.titleSmall)
                    Text("Diambil oleh: ${pkg.pickedUpBy}", style = MaterialTheme.typography.bodyMedium)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Foto serah terima paket",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { photoPreviewPkg = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun PackageTrackingCard(
    pkg: PackageRecord,
    onHandoverClick: () -> Unit,
    onRemindWaClick: () -> Unit,
    onViewPhotoClick: () -> Unit
) {
    val isAtPost = pkg.statusEnum() == PackageStatus.DI_POS_SATPAM
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = if (isAtPost) StatusPendingAmberBg else StatusSafeGreenBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isAtPost) Icons.Rounded.LocalShipping else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isAtPost) StatusPendingAmber else StatusSafeGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pkg.statusEnum().label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAtPost) StatusPendingAmber else StatusSafeGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = dateFmt.format(pkg.createdAt?.toDate() ?: Date()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Untuk: ${pkg.recipientName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Dari: ${pkg.senderFrom}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (pkg.recipientWa.isNotBlank()) {
                        "WA Penerima: ${pkg.recipientWa} (${pkg.waModeEnum().label})"
                    } else {
                        "Notifikasi: ${pkg.waModeEnum().label}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WhatsAppGreen
                )
            }

            if (isAtPost) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onHandoverClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("handover_package_button_${pkg.id}")
                    ) {
                        Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Serah Terima", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRemindWaClick,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = "Ingatkan lewat WA", tint = WhatsAppGreen)
                    }
                }
            } else {
                Surface(
                    color = StatusSafeGreenBg.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Diambil oleh: ${pkg.pickedUpBy}",
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusSafeGreen
                            )
                            pkg.pickedUpAt?.toDate()?.let { d ->
                                Text(
                                    text = "Waktu ambil: ${dateFmt.format(d)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!pkg.handoverPhotoBase64.isNullOrBlank()) {
                            TextButton(onClick = onViewPhotoClick) {
                                Text("Lihat Foto")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandoverPackageDialog(
    pkg: PackageRecord,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    var pickedUpBy by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Serah Terima Paket") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Paket untuk ${pkg.recipientName} (dari ${pkg.senderFrom})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pickedUpBy,
                    onValueChange = { pickedUpBy = it },
                    label = { Text("Diambil oleh siapa? *") },
                    placeholder = { Text("Contoh: Pembina Asrama Rudi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("handover_receiver_input")
                )
                PhotoAttachmentPicker(
                    label = "Foto Bukti Serah Terima (Opsional)",
                    photoBase64 = photoBase64,
                    onPhotoChanged = { photoBase64 = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickedUpBy.trim(), photoBase64) },
                enabled = pickedUpBy.trim().length >= 2 && !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = StatusSafeGreen),
                modifier = Modifier.testTag("confirm_handover_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                } else {
                    Text("Simpan Serah Terima")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
