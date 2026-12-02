package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StaffRole
import com.example.data.model.UserProfile
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalDispatchers
import com.example.util.ImageCompressionHelper
import com.example.viewmodel.PostSubmitAction
import kotlinx.coroutines.launch

@Composable
fun LiveSyncPulseBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "syncPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Surface(
        color = StatusSafeGreen.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(StatusSafeGreen)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Sync Aktif",
                style = MaterialTheme.typography.labelSmall,
                color = StatusSafeGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleSwitcherSheet(
    currentRole: StaffRole,
    onSelectRole: (StaffRole) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pilih Peran Stakeholder",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih peran Anda untuk menyesuaikan tampilan tugas dan kotak masuk notifikasi real-time:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StaffRole.entries.forEach { role ->
                        val selected = role == currentRole
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectRole(role)
                                    onDismiss()
                                }
                                .testTag("role_option_${role.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = role.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = role.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Peran aktif",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
fun PhotoAttachmentPicker(
    label: String,
    photoBase64: String?,
    onPhotoChanged: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                val compressed = ImageCompressionHelper.compressUriToBase64(context, uri)
                isProcessing = false
                if (compressed != null) onPhotoChanged(compressed)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            isProcessing = true
            scope.launch {
                val compressed = ImageCompressionHelper.compressUriToBase64(context, uri)
                isProcessing = false
                if (compressed != null) onPhotoChanged(compressed)
            }
        }
    }

    val decodedBitmap = remember(photoBase64) {
        ImageCompressionHelper.decodeBase64ToImageBitmap(photoBase64)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    val uri = ImageCompressionHelper.createTempCameraUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                },
                enabled = !isProcessing,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("pick_photo_camera_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kamera", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isProcessing,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("pick_photo_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Galeri", style = MaterialTheme.typography.labelLarge)
            }
        }

        AnimatedVisibility(visible = isProcessing) {
            Text(
                text = "Memproses & mengompres foto...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        AnimatedVisibility(visible = decodedBitmap != null) {
            decodedBitmap?.let { bitmap ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Lampiran foto bukti",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    IconButton(
                        onClick = { onPhotoChanged(null) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hapus foto",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PostSubmitDispatchDialog(
    action: PostSubmitAction,
    profile: UserProfile?,
    onMarkGaEmailSent: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    when (action) {
        is PostSubmitAction.PatrolGaEmailAlert -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = StatusAlertRed,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "Laporan Catatan Tersimpan!",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Log patroli ${action.checkpointName} sudah tercatat real-time di sistem dan notifikasi GA telah dibuat.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Email Kepala General Affair:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = action.gaEmail,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            ExternalDispatchers.launchEmailToGaHead(
                                context = context,
                                emailAddress = action.gaEmail,
                                subject = "[Patroli Satpam] Temuan di ${action.checkpointName}",
                                body = action.summaryBody
                            )
                            onMarkGaEmailSent(action.patrolId)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAlertRed),
                        modifier = Modifier.testTag("dispatch_ga_email_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim Email Kepala GA")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Nanti Saja")
                    }
                }
            )
        }

        is PostSubmitAction.WhatsAppDispatch -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = action.subtitle,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        action.ownerTargets.forEachIndexed { idx, (phone, msg) ->
                            FilledTonalButton(
                                onClick = {
                                    ExternalDispatchers.launchWhatsAppDirect(context, phone, msg)
                                },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("send_wa_owner_$idx")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, tint = WhatsAppGreen)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Kirim WA Pemilik ($phone)")
                            }
                        }

                        if (action.groupMessages.isNotEmpty()) {
                            val combinedGroupMessage = action.groupMessages.joinToString("\n\n---\n\n")
                            Button(
                                onClick = {
                                    ExternalDispatchers.launchWhatsAppGroup(
                                        context = context,
                                        groupUrl = profile?.waGroupInviteUrl ?: "",
                                        message = combinedGroupMessage
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("send_wa_group_button")
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Kirim ke WhatsApp Grup Sekolah")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Selesai")
                    }
                }
            )
        }

        is PostSubmitAction.SimpleSuccess -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusSafeGreen,
                        modifier = Modifier.size(40.dp)
                    )
                },
                title = {
                    Text("Berhasil Disimpan!", style = MaterialTheme.typography.titleLarge)
                },
                text = {
                    Text(action.message, style = MaterialTheme.typography.bodyMedium)
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSafeGreen)
                    ) {
                        Text("Oke")
                    }
                }
            )
        }
    }
}
