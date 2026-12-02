package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.NotificationChannel
import com.example.data.model.SchoolLevel
import com.example.data.model.StaffRole
import com.example.data.model.StakeholderNotification
import com.example.data.model.UserProfile
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusAlertRedBg
import com.example.ui.theme.StatusInfoBlue
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalDispatchers
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotifTabSection(val label: String) {
    INBOX("Kotak Masuk Notifikasi"),
    SETTINGS("Akun & Integrasi")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsSettingsScreen(
    notificationsState: UiState<List<StakeholderNotification>>,
    userProfile: UserProfile?,
    activeRole: StaffRole,
    isSubmitting: Boolean,
    onAcknowledge: (String) -> Unit,
    onSaveSettings: (
        displayName: String,
        whatsappNumber: String,
        gaHeadEmail: String,
        waGroupInviteUrl: String,
        activeRole: StaffRole,
        assignedLevels: List<SchoolLevel>
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(NotifTabSection.INBOX) }
    var filterMyRoleOnly by remember { mutableStateOf(true) }

    // Settings fields synced with profile
    var displayName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var whatsappNumber by remember(userProfile) { mutableStateOf(userProfile?.whatsappNumber ?: "") }
    var gaHeadEmail by remember(userProfile) {
        mutableStateOf(userProfile?.gaHeadEmail ?: "kepala.ga@sekolahsmart.sch.id")
    }
    var waGroupUrl by remember(userProfile) { mutableStateOf(userProfile?.waGroupInviteUrl ?: "") }
    var editRole by remember(userProfile) { mutableStateOf(userProfile?.roleEnum() ?: StaffRole.SATPAM) }
    var editLevels by remember(userProfile) {
        mutableStateOf(userProfile?.levelEnums()?.toSet() ?: emptySet())
    }

    LaunchedEffect(userProfile) {
        userProfile?.let {
            displayName = it.displayName
            whatsappNumber = it.whatsappNumber
            gaHeadEmail = it.gaHeadEmail
            waGroupUrl = it.waGroupInviteUrl
            editRole = it.roleEnum()
            editLevels = it.levelEnums().toSet()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Notifikasi & Pengaturan Pos",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotifTabSection.entries.forEach { tab ->
                        FilterChip(
                            selected = section == tab,
                            onClick = { section = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (tab == NotifTabSection.INBOX) Icons.Rounded.NotificationsActive else Icons.Rounded.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("notif_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (section == NotifTabSection.INBOX) {
            when (notificationsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Surface(
                        color = StatusAlertRedBg,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(notificationsState.message, color = StatusAlertRed, modifier = Modifier.padding(16.dp))
                    }
                }
                is UiState.Success -> {
                    val notifications = remember(notificationsState.data, filterMyRoleOnly, activeRole) {
                        if (!filterMyRoleOnly) {
                            notificationsState.data
                        } else {
                            notificationsState.data.filter { n ->
                                activeRole.name in n.targetRoles || activeRole.name in n.ccRoles
                            }
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = filterMyRoleOnly,
                                    onClick = { filterMyRoleOnly = true },
                                    label = { Text("Untuk ${activeRole.shortLabel}") }
                                )
                                FilterChip(
                                    selected = !filterMyRoleOnly,
                                    onClick = { filterMyRoleOnly = false },
                                    label = { Text("Semua Stakeholder") }
                                )
                            }
                        }

                        if (notifications.isEmpty()) {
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
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Belum ada notifikasi untuk ${activeRole.label}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Notifikasi otomatis muncul real-time saat ada patroli, paket, tamu, atau karyawan masuk.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(notifications, key = { it.id }) { notif ->
                                NotificationCard(
                                    notif = notif,
                                    activeRole = activeRole,
                                    onAcknowledge = { onAcknowledge(notif.id) },
                                    onDispatchExternal = {
                                        when (notif.channelEnum()) {
                                            NotificationChannel.EMAIL_GA -> {
                                                ExternalDispatchers.launchEmailToGaHead(
                                                    context = context,
                                                    emailAddress = notif.recipientContact,
                                                    subject = notif.title,
                                                    body = notif.message
                                                )
                                            }
                                            NotificationChannel.WHATSAPP_OWNER_AND_GROUP -> {
                                                if (notif.recipientContact.isNotBlank()) {
                                                    ExternalDispatchers.launchWhatsAppDirect(
                                                        context,
                                                        notif.recipientContact,
                                                        notif.message
                                                    )
                                                } else {
                                                    ExternalDispatchers.launchWhatsAppGroup(
                                                        context,
                                                        userProfile?.waGroupInviteUrl ?: "",
                                                        notif.message
                                                    )
                                                }
                                            }
                                            NotificationChannel.WHATSAPP_GROUP -> {
                                                ExternalDispatchers.launchWhatsAppGroup(
                                                    context,
                                                    userProfile?.waGroupInviteUrl ?: "",
                                                    notif.message
                                                )
                                            }
                                            NotificationChannel.IN_APP_ALERT -> Unit
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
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
                                text = "Sinkronisasi Akun & WhatsApp Satpam",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Nama Petugas / Stakeholder") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_name_input")
                            )
                            OutlinedTextField(
                                value = whatsappNumber,
                                onValueChange = { whatsappNumber = it },
                                label = { Text("Nomor Akun WhatsApp Satpam / Petugas") },
                                placeholder = { Text("Contoh: 081234567890") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_wa_input")
                            )
                            OutlinedTextField(
                                value = gaHeadEmail,
                                onValueChange = { gaHeadEmail = it },
                                label = { Text("Email Kepala General Affair (GA)") },
                                placeholder = { Text("kepala.ga@sekolahsmart.sch.id") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_ga_email_input")
                            )
                            OutlinedTextField(
                                value = waGroupUrl,
                                onValueChange = { waGroupUrl = it },
                                label = { Text("Tautan Undangan Grup WhatsApp (Opsional)") },
                                placeholder = { Text("https://chat.whatsapp.com/...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_wa_group_input")
                            )

                            Text(
                                text = "Peran Default:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StaffRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = editRole == role,
                                        onClick = { editRole = role },
                                        label = { Text(role.shortLabel) }
                                    )
                                }
                            }

                            if (editRole == StaffRole.KEPALA_SEKOLAH) {
                                Text(
                                    text = "Jenjang Sekolah yang Dipantau:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SchoolLevel.entries.forEach { lvl ->
                                        val selected = lvl in editLevels
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                editLevels = if (selected) editLevels - lvl else editLevels + lvl
                                            },
                                            label = { Text(lvl.label) }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveSettings(
                                        displayName,
                                        whatsappNumber,
                                        gaHeadEmail,
                                        waGroupUrl,
                                        editRole,
                                        editLevels.toList()
                                    )
                                },
                                enabled = !isSubmitting,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("save_settings_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simpan Pengaturan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlertRed),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Keluar Akun Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notif: StakeholderNotification,
    activeRole: StaffRole,
    onAcknowledge: () -> Unit,
    onDispatchExternal: () -> Unit
) {
    val isCc = activeRole.name in notif.ccRoles && activeRole.name !in notif.targetRoles
    val dateStr = remember(notif.createdAt) {
        SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(notif.createdAt?.toDate() ?: Date())
    }
    val ch = notif.channelEnum()

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (notif.acknowledged) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = notif.sourceEnum().label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (isCc) {
                        Surface(
                            color = StatusInfoBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Tembusan (CC)",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusInfoBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(text = notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = notif.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (notif.targetLevels.isNotEmpty()) {
                Text(
                    text = "Jenjang: ${notif.targetLevels.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (ch != NotificationChannel.IN_APP_ALERT) {
                    OutlinedButton(
                        onClick = onDispatchExternal,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(
                            imageVector = if (ch == NotificationChannel.EMAIL_GA) Icons.Rounded.Email else Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = if (ch == NotificationChannel.EMAIL_GA) StatusAlertRed else WhatsAppGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (ch == NotificationChannel.EMAIL_GA) "Buka Email GA" else "Kirim WA",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!notif.acknowledged) {
                    TextButton(onClick = onAcknowledge) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tandai Dibaca")
                    }
                } else {
                    Text(
                        text = "Sudah dibaca",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusSafeGreen
                    )
                }
            }
        }
    }
}
