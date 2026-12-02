package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.firebase.EmployeeDraft
import com.example.data.firebase.GuestDraft
import com.example.data.firebase.PackageDraft
import com.example.data.model.EmployeeDirection
import com.example.data.model.GuestPurposeCategory
import com.example.data.model.GuestRoutingEngine
import com.example.data.model.SchoolLevel
import com.example.data.model.StaffRole
import com.example.ui.theme.StatusInfoBlue
import com.example.ui.theme.StatusInfoBlueBg
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingAmberBg
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.StatusSafeGreenBg
import com.example.ui.theme.WhatsAppGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GatehouseObjectType(val label: String) {
    PAKET("Paket"),
    TAMU("Tamu"),
    KARYAWAN("Karyawan")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GatehouseInputScreen(
    activeRole: StaffRole,
    isSubmitting: Boolean,
    onSubmitPackages: (List<PackageDraft>, () -> Unit) -> Unit,
    onSubmitGuests: (List<GuestDraft>, () -> Unit) -> Unit,
    onSubmitEmployees: (List<EmployeeDraft>, () -> Unit) -> Unit
) {
    // 2 Input Methods: Satuan (1 record) vs Mode Khusus (Multi-Record dalam 1 submit)
    var batchMode by remember { mutableStateOf(false) }
    var selectedObject by remember { mutableStateOf(GatehouseObjectType.PAKET) }

    // Package state
    var pkgSender by remember { mutableStateOf("") }
    var pkgRecipient by remember { mutableStateOf("") }
    var pkgWa by remember { mutableStateOf("") }
    val pkgQueue = remember { mutableStateListOf<PackageDraft>() }

    // Guest state
    var guestName by remember { mutableStateOf("") }
    var guestVehicle by remember { mutableStateOf("") }
    var guestOrigin by remember { mutableStateOf("") }
    var guestCategory by remember { mutableStateOf(GuestPurposeCategory.A_BOS) }
    var guestLevels by remember { mutableStateOf(setOf(SchoolLevel.SD)) }
    var guestDetail by remember { mutableStateOf("") }
    var guestImportant by remember { mutableStateOf(false) }
    var guestVisitMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showGuestDatePicker by remember { mutableStateOf(false) }
    var showGuestTimePicker by remember { mutableStateOf(false) }
    val guestQueue = remember { mutableStateListOf<GuestDraft>() }

    // Employee state
    var empName by remember { mutableStateOf("") }
    var empDirection by remember { mutableStateOf(EmployeeDirection.MASUK) }
    var empTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var empNotes by remember { mutableStateOf("") }
    var showEmpTimePicker by remember { mutableStateOf(false) }
    val empQueue = remember { mutableStateListOf<EmployeeDraft>() }

    val dateTimeFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")) }
    val timeOnlyFormatter = remember { SimpleDateFormat("HH:mm", Locale("id", "ID")) }

    fun resetPackageForm() {
        pkgSender = ""
        pkgRecipient = ""
        pkgWa = ""
    }

    fun resetGuestForm() {
        guestName = ""
        guestVehicle = ""
        guestOrigin = ""
        guestDetail = ""
        guestImportant = false
        guestVisitMillis = System.currentTimeMillis()
    }

    fun resetEmpForm() {
        empName = ""
        empNotes = ""
        empTimeMillis = System.currentTimeMillis()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Mode Input Switch: Formulir Satuan vs Mode Khusus (Banyak Record 1x Submit)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pencatatan Pos Satpam",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Diinput oleh: ${activeRole.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ModeSelectorPill(
                            title = "Formulir Satuan",
                            subtitle = "1 data per kirim",
                            selected = !batchMode,
                            onClick = { batchMode = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_satuan_button")
                        )
                        ModeSelectorPill(
                            title = "Mode Khusus",
                            subtitle = "Banyak data 1x kirim",
                            selected = batchMode,
                            onClick = { batchMode = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_khusus_batch_button")
                        )
                    }
                }
            }
        }

        // 2. Clickable Object Cards (NOT Dropdown): Paket / Tamu / Karyawan
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih Objek yang Dicatat (Ketuk Kartu):",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ObjectTypeCard(
                        icon = Icons.Rounded.Inventory2,
                        label = "Paket",
                        accent = StatusPendingAmber,
                        selected = selectedObject == GatehouseObjectType.PAKET,
                        onClick = { selectedObject = GatehouseObjectType.PAKET },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_object_paket")
                    )
                    ObjectTypeCard(
                        icon = Icons.Rounded.Badge,
                        label = "Tamu",
                        accent = StatusInfoBlue,
                        selected = selectedObject == GatehouseObjectType.TAMU,
                        onClick = { selectedObject = GatehouseObjectType.TAMU },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_object_tamu")
                    )
                    ObjectTypeCard(
                        icon = Icons.Rounded.Person,
                        label = "Karyawan",
                        accent = StatusSafeGreen,
                        selected = selectedObject == GatehouseObjectType.KARYAWAN,
                        onClick = { selectedObject = GatehouseObjectType.KARYAWAN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_object_karyawan")
                    )
                }
            }
        }

        // 3. Dynamic Form based on selected object
        item {
            AnimatedContent(
                targetState = selectedObject,
                label = "objectForm"
            ) { obj ->
                when (obj) {
                    GatehouseObjectType.PAKET -> {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Form Paket Datang",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusPendingAmber
                                )
                                OutlinedTextField(
                                    value = pkgSender,
                                    onValueChange = { pkgSender = it },
                                    label = { Text("Dari mana paketnya? *") },
                                    placeholder = { Text("Contoh: JNE Express, Shopee, Orang Tua Siswa") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("package_sender_input")
                                )
                                OutlinedTextField(
                                    value = pkgRecipient,
                                    onValueChange = { pkgRecipient = it },
                                    label = { Text("Untuk siapa tujuan paketnya? *") },
                                    placeholder = { Text("Contoh: Pembina Asrama Ahmad") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("package_recipient_input")
                                )
                                OutlinedTextField(
                                    value = pkgWa,
                                    onValueChange = { pkgWa = it },
                                    label = { Text("Nomor WA Penerima (Opsional)") },
                                    placeholder = { Text("Contoh: 081234567890") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("package_wa_input")
                                )

                                Surface(
                                    color = WhatsAppGreen.copy(alpha = 0.12f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = WhatsAppGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (pkgWa.isNotBlank()) {
                                                "Otomatis kirim notifikasi ke WA Pemilik Paket DAN WhatsApp Grup."
                                            } else {
                                                "Nomor WA kosong: otomatis hanya dikirim ke WhatsApp Grup Sekolah."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WhatsAppGreen
                                        )
                                    }
                                }

                                val validPkg = pkgSender.trim().isNotBlank() && pkgRecipient.trim().isNotBlank()
                                if (batchMode) {
                                    OutlinedButton(
                                        onClick = {
                                            pkgQueue.add(
                                                PackageDraft(
                                                    senderFrom = pkgSender.trim(),
                                                    recipientName = pkgRecipient.trim(),
                                                    recipientWa = pkgWa.trim()
                                                )
                                            )
                                            resetPackageForm()
                                        },
                                        enabled = validPkg,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("add_package_to_batch_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah ke Daftar Antrean (${pkgQueue.size})")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val draft = PackageDraft(
                                                senderFrom = pkgSender.trim(),
                                                recipientName = pkgRecipient.trim(),
                                                recipientWa = pkgWa.trim()
                                            )
                                            onSubmitPackages(listOf(draft)) { resetPackageForm() }
                                        },
                                        enabled = validPkg && !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusPendingAmber),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("submit_package_button")
                                    ) {
                                        if (isSubmitting) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                                        } else {
                                            Icon(Icons.Rounded.Send, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Simpan Paket & Kirim Notif WA", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GatehouseObjectType.TAMU -> {
                        val routing = GuestRoutingEngine.route(guestCategory)
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Form Kedatangan Tamu / Visitor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusInfoBlue
                                )
                                OutlinedTextField(
                                    value = guestName,
                                    onValueChange = { guestName = it },
                                    label = { Text("Nama Tamu / Visitor *") },
                                    placeholder = { Text("Contoh: Ibu Ratna / Bapak Budi") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guest_name_input")
                                )
                                OutlinedTextField(
                                    value = guestOrigin,
                                    onValueChange = { guestOrigin = it },
                                    label = { Text("Dari mana? (Asal / Instansi) *") },
                                    placeholder = { Text("Contoh: Dinas Pendidikan / Orang Tua / PT Maju") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guest_origin_input")
                                )
                                OutlinedTextField(
                                    value = guestVehicle,
                                    onValueChange = { guestVehicle = it },
                                    label = { Text("Kendaraan / Plat Nomor (Opsional)") },
                                    placeholder = { Text("Contoh: Mobil B 1234 XYZ / Motor") },
                                    leadingIcon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guest_vehicle_input")
                                )

                                // Adjustable Date & Time (Defaults to current time)
                                Text(
                                    text = "Waktu & Tanggal Kunjungan (Dapat Diubah):",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { showGuestDatePicker = true },
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("guest_date_button")
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(guestVisitMillis)),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showGuestTimePicker = true },
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(0.8f)
                                            .height(48.dp)
                                            .testTag("guest_time_button")
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = timeOnlyFormatter.format(Date(guestVisitMillis)),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                // Purpose A - E clickable cards
                                Text(
                                    text = "Tujuan Tamu (Pilih A - E):",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GuestPurposeCategory.entries.forEach { cat ->
                                        val isSel = guestCategory == cat
                                        Surface(
                                            color = if (isSel) StatusInfoBlueBg else MaterialTheme.colorScheme.surfaceVariant,
                                            border = if (isSel) BorderStroke(1.5.dp, StatusInfoBlue) else null,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(MaterialTheme.shapes.small)
                                                .clickable { guestCategory = cat }
                                                .testTag("guest_purpose_${cat.code.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (isSel) StatusInfoBlue else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = cat.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSel) StatusInfoBlue else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                // Multi-select PAUD, SD, SMP, SMA for A, B, C, D
                                AnimatedVisibility(
                                    visible = guestCategory.requiresLevels,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Pilih Jenjang (bisa lebih dari 1):",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            SchoolLevel.entries.forEach { lvl ->
                                                val checked = lvl in guestLevels
                                                FilterChip(
                                                    selected = checked,
                                                    onClick = {
                                                        guestLevels = if (checked) {
                                                            guestLevels - lvl
                                                        } else {
                                                            guestLevels + lvl
                                                        }
                                                    },
                                                    label = { Text(lvl.label, fontWeight = FontWeight.SemiBold) },
                                                    modifier = Modifier.testTag("guest_level_${lvl.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = guestDetail,
                                    onValueChange = { guestDetail = it },
                                    label = { Text("Apa keperluannya? *") },
                                    placeholder = { Text("Tuliskan detail keperluan tamu...") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guest_detail_input")
                                )

                                // Important Guest Toggle -> WhatsApp Group
                                Surface(
                                    color = StatusPendingAmberBg.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = StatusPendingAmber)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("Tamu Penting (Notif WA Grup)", style = MaterialTheme.typography.titleSmall)
                                                Text("Kirim pengumuman otomatis ke WhatsApp Grup", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Switch(
                                            checked = guestImportant,
                                            onCheckedChange = { guestImportant = it },
                                            modifier = Modifier.testTag("guest_important_switch")
                                        )
                                    }
                                }

                                // Auto Routing Preview
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Penerima Notifikasi Otomatis:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "• Kepada: ${routing.targetRoles.joinToString(", ") { it.label }}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "• Tembusan (CC): ${routing.ccRoles.joinToString(", ") { it.label }}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                val validGuest = guestName.trim().isNotBlank() &&
                                    guestOrigin.trim().isNotBlank() &&
                                    guestDetail.trim().isNotBlank() &&
                                    (!guestCategory.requiresLevels || guestLevels.isNotEmpty())

                                if (batchMode) {
                                    OutlinedButton(
                                        onClick = {
                                            guestQueue.add(
                                                GuestDraft(
                                                    guestName = guestName.trim(),
                                                    vehicleInfo = guestVehicle.trim(),
                                                    originFrom = guestOrigin.trim(),
                                                    purposeCategory = guestCategory,
                                                    schoolLevels = if (guestCategory.requiresLevels) guestLevels.toList() else emptyList(),
                                                    purposeDetail = guestDetail.trim(),
                                                    importantGuest = guestImportant,
                                                    visitDateMillis = guestVisitMillis
                                                )
                                            )
                                            resetGuestForm()
                                        },
                                        enabled = validGuest,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("add_guest_to_batch_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah Tamu ke Antrean (${guestQueue.size})")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val draft = GuestDraft(
                                                guestName = guestName.trim(),
                                                vehicleInfo = guestVehicle.trim(),
                                                originFrom = guestOrigin.trim(),
                                                purposeCategory = guestCategory,
                                                schoolLevels = if (guestCategory.requiresLevels) guestLevels.toList() else emptyList(),
                                                purposeDetail = guestDetail.trim(),
                                                importantGuest = guestImportant,
                                                visitDateMillis = guestVisitMillis
                                            )
                                            onSubmitGuests(listOf(draft)) { resetGuestForm() }
                                        },
                                        enabled = validGuest && !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusInfoBlue),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("submit_guest_button")
                                    ) {
                                        if (isSubmitting) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                                        } else {
                                            Icon(Icons.Rounded.Send, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Simpan Tamu & Kirim Notifikasi", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GatehouseObjectType.KARYAWAN -> {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Form Keluar-Masuk Karyawan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusSafeGreen
                                )
                                OutlinedTextField(
                                    value = empName,
                                    onValueChange = { empName = it },
                                    label = { Text("Siapa karyawannya? (Nama) *") },
                                    placeholder = { Text("Contoh: Pak Agus (Guru) / Bu Siti (TU)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("employee_name_input")
                                )

                                Text(
                                    text = "Status Aktivitas:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    DirectionButtonCard(
                                        icon = Icons.Rounded.Login,
                                        label = "Masuk",
                                        color = StatusSafeGreen,
                                        selected = empDirection == EmployeeDirection.MASUK,
                                        onClick = { empDirection = EmployeeDirection.MASUK },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("employee_masuk_button")
                                    )
                                    DirectionButtonCard(
                                        icon = Icons.Rounded.Logout,
                                        label = "Keluar",
                                        color = StatusPendingAmber,
                                        selected = empDirection == EmployeeDirection.KELUAR,
                                        onClick = { empDirection = EmployeeDirection.KELUAR },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("employee_keluar_button")
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showEmpTimePicker = true },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("employee_time_button")
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Jam Kejadian: ${timeOnlyFormatter.format(Date(empTimeMillis))} (Ketuk untuk ubah)")
                                }

                                OutlinedTextField(
                                    value = empNotes,
                                    onValueChange = { empNotes = it },
                                    label = { Text("Catatan (Opsional)") },
                                    placeholder = { Text("Contoh: Izin dinas luar / Terlambat") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Surface(
                                    color = StatusSafeGreenBg,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Saat disimpan, notifikasi otomatis masuk ke Tim HR dan Manajemen.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusSafeGreen,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                val validEmp = empName.trim().isNotBlank()
                                if (batchMode) {
                                    OutlinedButton(
                                        onClick = {
                                            empQueue.add(
                                                EmployeeDraft(
                                                    employeeName = empName.trim(),
                                                    direction = empDirection,
                                                    eventTimeText = timeOnlyFormatter.format(Date(empTimeMillis)),
                                                    eventTimeMillis = empTimeMillis,
                                                    notes = empNotes.trim()
                                                )
                                            )
                                            resetEmpForm()
                                        },
                                        enabled = validEmp,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("add_employee_to_batch_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah Karyawan ke Antrean (${empQueue.size})")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            val draft = EmployeeDraft(
                                                employeeName = empName.trim(),
                                                direction = empDirection,
                                                eventTimeText = timeOnlyFormatter.format(Date(empTimeMillis)),
                                                eventTimeMillis = empTimeMillis,
                                                notes = empNotes.trim()
                                            )
                                            onSubmitEmployees(listOf(draft)) { resetEmpForm() }
                                        },
                                        enabled = validEmp && !isSubmitting,
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusSafeGreen),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("submit_employee_button")
                                    ) {
                                        if (isSubmitting) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                                        } else {
                                            Icon(Icons.Rounded.Send, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Simpan & Notif HR + Manajemen", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Batch Queue Review & 1-Tap Submit All (Mode Khusus)
        item {
            val totalQueued = pkgQueue.size + guestQueue.size + empQueue.size
            AnimatedVisibility(visible = batchMode && totalQueued > 0) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Daftar Antrean Mode Khusus ($totalQueued Record)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        pkgQueue.forEachIndexed { idx, item ->
                            QueueRowItem(
                                title = "📦 Paket: ${item.recipientName}",
                                subtitle = "Dari ${item.senderFrom} • ${item.recipientWa.ifBlank { "Grup WA" }}",
                                onRemove = { pkgQueue.removeAt(idx) }
                            )
                        }
                        guestQueue.forEachIndexed { idx, item ->
                            QueueRowItem(
                                title = "🪪 Tamu: ${item.guestName}",
                                subtitle = "${item.purposeCategory.shortTitle} • ${dateTimeFormatter.format(Date(item.visitDateMillis))}",
                                onRemove = { guestQueue.removeAt(idx) }
                            )
                        }
                        empQueue.forEachIndexed { idx, item ->
                            QueueRowItem(
                                title = "👔 ${item.employeeName}",
                                subtitle = "${item.direction.label} jam ${item.eventTimeText}",
                                onRemove = { empQueue.removeAt(idx) }
                            )
                        }

                        Button(
                            onClick = {
                                if (pkgQueue.isNotEmpty()) {
                                    val copy = pkgQueue.toList()
                                    onSubmitPackages(copy) { pkgQueue.clear() }
                                }
                                if (guestQueue.isNotEmpty()) {
                                    val copy = guestQueue.toList()
                                    onSubmitGuests(copy) { guestQueue.clear() }
                                }
                                if (empQueue.isNotEmpty()) {
                                    val copy = empQueue.toList()
                                    onSubmitEmployees(copy) { empQueue.clear() }
                                }
                            },
                            enabled = !isSubmitting,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("submit_all_batch_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simpan Semua Sekaligus ($totalQueued Record)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showGuestDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = guestVisitMillis)
        DatePickerDialog(
            onDismissRequest = { showGuestDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { pickedDate ->
                            val oldCal = Calendar.getInstance().apply { timeInMillis = guestVisitMillis }
                            val newCal = Calendar.getInstance().apply { timeInMillis = pickedDate }
                            newCal.set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                            newCal.set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                            guestVisitMillis = newCal.timeInMillis
                        }
                        showGuestDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showGuestTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = guestVisitMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showGuestTimePicker = false },
            title = { Text("Ubah Jam Kunjungan") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    cal.set(Calendar.HOUR_OF_DAY, timeState.hour)
                    cal.set(Calendar.MINUTE, timeState.minute)
                    guestVisitMillis = cal.timeInMillis
                    showGuestTimePicker = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showGuestTimePicker = false }) { Text("Batal") }
            }
        )
    }

    if (showEmpTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = empTimeMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showEmpTimePicker = false },
            title = { Text("Ubah Jam Kejadian Karyawan") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    cal.set(Calendar.HOUR_OF_DAY, timeState.hour)
                    cal.set(Calendar.MINUTE, timeState.minute)
                    empTimeMillis = cal.timeInMillis
                    showEmpTimePicker = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showEmpTimePicker = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ModeSelectorPill(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ObjectTypeCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "objScale"
    )
    Surface(
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .scale(scale)
            .height(92.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DirectionButtonCard(
    icon: ImageVector,
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(2.dp, color) else null,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .height(54.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) color else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QueueRowItem(
    title: String,
    subtitle: String,
    onRemove: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = "Hapus dari antrean", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
