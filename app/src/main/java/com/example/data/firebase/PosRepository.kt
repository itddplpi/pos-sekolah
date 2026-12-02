package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.EmployeeDirection
import com.example.data.model.EmployeeLog
import com.example.data.model.GuestLog
import com.example.data.model.GuestPurposeCategory
import com.example.data.model.GuestRoutingEngine
import com.example.data.model.NotificationChannel
import com.example.data.model.NotificationSourceType
import com.example.data.model.PackageRecord
import com.example.data.model.PackageStatus
import com.example.data.model.PatrolLog
import com.example.data.model.PatrolStatus
import com.example.data.model.SchoolLevel
import com.example.data.model.StaffRole
import com.example.data.model.StakeholderNotification
import com.example.data.model.UserProfile
import com.example.data.model.WaNotificationMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PackageDraft(
    val senderFrom: String,
    val recipientName: String,
    val recipientWa: String
)

data class GuestDraft(
    val guestName: String,
    val vehicleInfo: String,
    val originFrom: String,
    val purposeCategory: GuestPurposeCategory,
    val schoolLevels: List<SchoolLevel>,
    val purposeDetail: String,
    val importantGuest: Boolean,
    val visitDateMillis: Long
)

data class EmployeeDraft(
    val employeeName: String,
    val direction: EmployeeDirection,
    val eventTimeText: String,
    val eventTimeMillis: Long,
    val notes: String
)

data class PatrolSubmitResult(
    val patrolId: String,
    val requiresGaEmail: Boolean,
    val gaEmailTarget: String,
    val summaryText: String
)

data class BatchSubmitOutcome(
    val savedCount: Int,
    val waOwnerTargets: List<Pair<String, String>>,
    val waGroupMessages: List<String>
)

class PosRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

    private fun <T> observeMemberCollection(
        collectionName: String,
        clazz: Class<T>,
        sortSelector: (T) -> Long
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collectionName)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending(sortSelector)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePatrolLogs(): Flow<List<PatrolLog>> =
        observeMemberCollection("patrol_logs", PatrolLog::class.java) {
            it.createdAt?.toDate()?.time ?: 0L
        }

    fun observePackages(): Flow<List<PackageRecord>> =
        observeMemberCollection("packages", PackageRecord::class.java) {
            it.createdAt?.toDate()?.time ?: 0L
        }

    fun observeGuestLogs(): Flow<List<GuestLog>> =
        observeMemberCollection("guest_logs", GuestLog::class.java) {
            it.createdAt?.toDate()?.time ?: it.visitDateMillis
        }

    fun observeEmployeeLogs(): Flow<List<EmployeeLog>> =
        observeMemberCollection("employee_logs", EmployeeLog::class.java) {
            it.createdAt?.toDate()?.time ?: it.eventTimeMillis
        }

    fun observeNotifications(): Flow<List<StakeholderNotification>> =
        observeMemberCollection("stakeholder_notifications", StakeholderNotification::class.java) {
            it.createdAt?.toDate()?.time ?: 0L
        }

    suspend fun ensureUserProfile(defaultName: String, defaultEmail: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = defaultName.trim().ifBlank { "Petugas Sekolah" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to defaultEmail.trim().take(120),
                    "whatsappNumber" to "",
                    "gaHeadEmail" to "kepala.ga@sekolahsmart.sch.id",
                    "waGroupInviteUrl" to "",
                    "activeRole" to StaffRole.SATPAM.name,
                    "assignedLevels" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        whatsappNumber: String,
        gaHeadEmail: String,
        waGroupInviteUrl: String,
        activeRole: StaffRole,
        assignedLevels: List<SchoolLevel>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().ifBlank { "Petugas Sekolah" }.take(80)
            val docRef = db.collection("users").document(uid)
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "whatsappNumber" to whatsappNumber.trim().take(25),
                    "gaHeadEmail" to gaHeadEmail.trim().take(120),
                    "waGroupInviteUrl" to waGroupInviteUrl.trim().take(200),
                    "activeRole" to activeRole.name,
                    "assignedLevels" to assignedLevels.map { it.name }.distinct().take(4),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPatrolLog(
        checkpointCode: String,
        checkpointName: String,
        status: PatrolStatus,
        chronology: String,
        photoBase64: String?,
        profile: UserProfile?
    ): Result<PatrolSubmitResult> {
        var docPath = "patrol_logs"
        return try {
            val uid = requireUserId()
            val cleanCode = checkpointCode.trim().ifBlank { "QR-POS" }.take(60)
            val cleanName = checkpointName.trim().ifBlank { "Titik Patroli" }.take(100)
            val cleanChronology = if (status == PatrolStatus.ADA_CATATAN) {
                chronology.trim().take(1000)
            } else {
                ""
            }
            require(status == PatrolStatus.AMAN_TERKENDALI || cleanChronology.length >= 3) {
                "Deskripsi kronologi minimal 3 karakter jika ada catatan."
            }

            val reporterName = profile?.displayName?.ifBlank { "Satpam Sekolah" }?.take(80) ?: "Satpam Sekolah"
            val reporterWa = profile?.whatsappNumber?.take(25) ?: ""
            val gaEmail = profile?.gaHeadEmail?.ifBlank { "kepala.ga@sekolahsmart.sch.id" }?.take(120)
                ?: "kepala.ga@sekolahsmart.sch.id"

            val patrolRef = db.collection("patrol_logs").document()
            docPath = patrolRef.path
            val batch = db.batch()

            val patrolPayload = mutableMapOf<String, Any?>(
                "createdByUid" to uid,
                "memberUids" to listOf(uid),
                "checkpointCode" to cleanCode,
                "checkpointName" to cleanName,
                "status" to status.name,
                "chronology" to cleanChronology,
                "photoBase64" to if (status == PatrolStatus.ADA_CATATAN) photoBase64?.take(300000) else null,
                "reporterName" to reporterName,
                "reporterWa" to reporterWa,
                "gaEmailTarget" to gaEmail,
                "emailDispatched" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            batch.set(patrolRef, patrolPayload)

            val notifSummary = if (status == PatrolStatus.ADA_CATATAN) {
                "Laporan Patroli ADA CATATAN di $cleanName ($cleanCode) oleh $reporterName.\nKronologi: $cleanChronology"
            } else {
                "Patroli di $cleanName ($cleanCode) dilaporkan Aman Terkendali."
            }

            if (status == PatrolStatus.ADA_CATATAN) {
                val notifRef = db.collection("stakeholder_notifications").document()
                val notifPayload = mapOf(
                    "createdByUid" to uid,
                    "memberUids" to listOf(uid),
                    "sourceType" to NotificationSourceType.PATROL.name,
                    "sourceId" to patrolRef.id,
                    "targetRoles" to listOf(StaffRole.GENERAL_AFFAIR.name, StaffRole.MANAJEMEN.name),
                    "ccRoles" to emptyList<String>(),
                    "targetLevels" to emptyList<String>(),
                    "channel" to NotificationChannel.EMAIL_GA.name,
                    "title" to "Temuan Patroli: $cleanName",
                    "message" to notifSummary.take(1000),
                    "recipientContact" to gaEmail,
                    "acknowledged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(notifRef, notifPayload)
            }

            batch.commit().await()
            Result.success(
                PatrolSubmitResult(
                    patrolId = patrolRef.id,
                    requiresGaEmail = status == PatrolStatus.ADA_CATATAN,
                    gaEmailTarget = gaEmail,
                    summaryText = notifSummary
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markPatrolEmailDispatched(patrolId: String): Result<Unit> {
        val path = "patrol_logs/$patrolId"
        return try {
            requireUserId()
            require(patrolId.isNotBlank())
            db.collection("patrol_logs").document(patrolId)
                .update(
                    mapOf(
                        "emailDispatched" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPackagesBatch(
        drafts: List<PackageDraft>,
        recordedByRole: StaffRole
    ): Result<BatchSubmitOutcome> {
        var docPath = "packages"
        return try {
            val uid = requireUserId()
            require(drafts.isNotEmpty()) { "Minimal 1 data paket harus diisi." }

            val batch = db.batch()
            val ownerTargets = mutableListOf<Pair<String, String>>()
            val groupMessages = mutableListOf<String>()

            drafts.forEach { draft ->
                val sender = draft.senderFrom.trim().take(120)
                val recipient = draft.recipientName.trim().take(120)
                val waNumber = draft.recipientWa.trim().take(25)
                require(sender.isNotBlank() && recipient.isNotBlank()) {
                    "Asal paket dan tujuan penerima wajib diisi."
                }

                val hasOwnerWa = waNumber.isNotBlank()
                val waMode = if (hasOwnerWa) WaNotificationMode.OWNER_AND_GROUP else WaNotificationMode.GROUP_ONLY
                val pkgRef = db.collection("packages").document()
                docPath = pkgRef.path

                val pkgPayload = mapOf(
                    "createdByUid" to uid,
                    "memberUids" to listOf(uid),
                    "senderFrom" to sender,
                    "recipientName" to recipient,
                    "recipientWa" to waNumber,
                    "waNotificationMode" to waMode.name,
                    "status" to PackageStatus.DI_POS_SATPAM.name,
                    "pickedUpBy" to "",
                    "recordedByRole" to recordedByRole.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(pkgRef, pkgPayload)

                val groupMsg = "📦 *Info Paket Pos Satpam*\nUntuk: *$recipient*\nDari: $sender\nStatus: Sudah tiba & tersimpan di Pos Satpam. Mohon segera diambil."
                groupMessages += groupMsg
                if (hasOwnerWa) {
                    val ownerMsg = "Halo Bapak/Ibu *$recipient*, ada paket dari *$sender* yang telah tiba di Pos Satpam Sekolah. Silakan diambil di Pos Satpam."
                    ownerTargets += (waNumber to ownerMsg)
                }

                val notifRef = db.collection("stakeholder_notifications").document()
                val notifPayload = mapOf(
                    "createdByUid" to uid,
                    "memberUids" to listOf(uid),
                    "sourceType" to NotificationSourceType.PACKAGE.name,
                    "sourceId" to pkgRef.id,
                    "targetRoles" to listOf(
                        StaffRole.GENERAL_AFFAIR.name,
                        StaffRole.ASRAMA.name,
                        StaffRole.MANAJEMEN.name
                    ),
                    "ccRoles" to listOf(StaffRole.SATPAM.name),
                    "targetLevels" to emptyList<String>(),
                    "channel" to if (hasOwnerWa) {
                        NotificationChannel.WHATSAPP_OWNER_AND_GROUP.name
                    } else {
                        NotificationChannel.WHATSAPP_GROUP.name
                    },
                    "title" to "Paket Baru: $recipient",
                    "message" to "Paket dari $sender untuk $recipient telah dicatat di Pos Satpam (${waMode.label}).".take(1000),
                    "recipientContact" to waNumber,
                    "acknowledged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(notifRef, notifPayload)
            }

            batch.commit().await()
            Result.success(
                BatchSubmitOutcome(
                    savedCount = drafts.size,
                    waOwnerTargets = ownerTargets,
                    waGroupMessages = groupMessages
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun handoverPackage(
        pkg: PackageRecord,
        pickedUpBy: String,
        handoverPhotoBase64: String?
    ): Result<Unit> {
        val path = "packages/${pkg.id}"
        return try {
            val uid = requireUserId()
            val receiver = pickedUpBy.trim().take(120)
            require(pkg.id.isNotBlank())
            require(receiver.length >= 2) { "Nama pengambil paket minimal 2 karakter." }

            val batch = db.batch()
            val pkgRef = db.collection("packages").document(pkg.id)
            val updates = mutableMapOf<String, Any?>(
                "status" to PackageStatus.SUDAH_DIAMBIL.name,
                "pickedUpBy" to receiver,
                "handoverPhotoBase64" to handoverPhotoBase64?.take(300000),
                "pickedUpAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.update(pkgRef, updates)

            val notifRef = db.collection("stakeholder_notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "createdByUid" to uid,
                    "memberUids" to listOf(uid),
                    "sourceType" to NotificationSourceType.PACKAGE.name,
                    "sourceId" to pkg.id,
                    "targetRoles" to listOf(
                        StaffRole.GENERAL_AFFAIR.name,
                        StaffRole.ASRAMA.name,
                        StaffRole.MANAJEMEN.name,
                        StaffRole.SATPAM.name
                    ),
                    "ccRoles" to emptyList<String>(),
                    "targetLevels" to emptyList<String>(),
                    "channel" to NotificationChannel.IN_APP_ALERT.name,
                    "title" to "Paket Diambil: ${pkg.recipientName}",
                    "message" to "Paket untuk ${pkg.recipientName} (dari ${pkg.senderFrom}) telah diambil oleh $receiver.".take(1000),
                    "recipientContact" to "",
                    "acknowledged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitGuestsBatch(
        drafts: List<GuestDraft>,
        recordedByRole: StaffRole
    ): Result<BatchSubmitOutcome> {
        var docPath = "guest_logs"
        return try {
            val uid = requireUserId()
            require(drafts.isNotEmpty()) { "Minimal 1 data tamu harus diisi." }

            val dateFormatter = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID"))
            val batch = db.batch()
            val groupMessages = mutableListOf<String>()

            drafts.forEach { draft ->
                val guestName = draft.guestName.trim().take(120)
                val originFrom = draft.originFrom.trim().take(150)
                val detail = draft.purposeDetail.trim().take(500)
                require(guestName.isNotBlank() && originFrom.isNotBlank() && detail.isNotBlank()) {
                    "Nama tamu, asal tamu, dan keperluan wajib diisi."
                }
                val levels = if (draft.purposeCategory.requiresLevels) {
                    require(draft.schoolLevels.isNotEmpty()) {
                        "Pilih minimal 1 jenjang sekolah (PAUD/SD/SMP/SMA) untuk tujuan ini."
                    }
                    draft.schoolLevels.map { it.name }.distinct().take(4)
                } else {
                    emptyList()
                }

                val routing = GuestRoutingEngine.route(draft.purposeCategory)
                val targetNames = routing.targetRoles.map { it.name }
                val ccNames = routing.ccRoles.map { it.name }

                val guestRef = db.collection("guest_logs").document()
                docPath = guestRef.path
                val payload = mapOf(
                    "createdByUid" to uid,
                    "memberUids" to listOf(uid),
                    "guestName" to guestName,
                    "vehicleInfo" to draft.vehicleInfo.trim().take(80),
                    "originFrom" to originFrom,
                    "purposeCategory" to draft.purposeCategory.name,
                    "schoolLevels" to levels,
                    "purposeDetail" to detail,
                    "importantGuest" to draft.importantGuest,
                    "visitDateMillis" to draft.visitDateMillis.coerceAtLeast(0L),
                    "recordedByRole" to recordedByRole.name,
                    "targetRoles" to targetNames,
                    "ccRoles" to ccNames,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(guestRef, payload)

                val levelLabel = if (levels.isNotEmpty()) " [${levels.joinToString(", ")}]" else ""
                val timeLabel = dateFormatter.format(Date(draft.visitDateMillis))
                val channel = if (draft.importantGuest) {
                    NotificationChannel.WHATSAPP_GROUP
                } else {
                    NotificationChannel.IN_APP_ALERT
                }

                if (draft.importantGuest) {
                    groupMessages += "🪪 *Tamu Penting Tiba*\nNama: *$guestName*\nAsal: $originFrom\nTujuan: ${draft.purposeCategory.title}$levelLabel\nKeperluan: $detail\nWaktu: $timeLabel"
                }

                val notifRef = db.collection("stakeholder_notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "createdByUid" to uid,
                        "memberUids" to listOf(uid),
                        "sourceType" to NotificationSourceType.GUEST.name,
                        "sourceId" to guestRef.id,
                        "targetRoles" to targetNames,
                        "ccRoles" to ccNames,
                        "targetLevels" to levels,
                        "channel" to channel.name,
                        "title" to "Tamu: $guestName (${draft.purposeCategory.shortTitle})",
                        "message" to "$guestName dari $originFrom — Tujuan: ${draft.purposeCategory.title}$levelLabel. Keperluan: $detail (Waktu: $timeLabel).".take(1000),
                        "recipientContact" to "",
                        "acknowledged" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(
                BatchSubmitOutcome(
                    savedCount = drafts.size,
                    waOwnerTargets = emptyList(),
                    waGroupMessages = groupMessages
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitEmployeesBatch(
        drafts: List<EmployeeDraft>,
        recordedByRole: StaffRole
    ): Result<Int> {
        var docPath = "employee_logs"
        return try {
            val uid = requireUserId()
            require(drafts.isNotEmpty()) { "Minimal 1 data karyawan harus diisi." }

            val batch = db.batch()
            drafts.forEach { draft ->
                val empName = draft.employeeName.trim().take(120)
                val timeText = draft.eventTimeText.trim().ifBlank { "00:00" }.take(30)
                require(empName.isNotBlank()) { "Nama karyawan wajib diisi." }

                val empRef = db.collection("employee_logs").document()
                docPath = empRef.path
                batch.set(
                    empRef,
                    mapOf(
                        "createdByUid" to uid,
                        "memberUids" to listOf(uid),
                        "employeeName" to empName,
                        "direction" to draft.direction.name,
                        "eventTimeText" to timeText,
                        "eventTimeMillis" to draft.eventTimeMillis.coerceAtLeast(0L),
                        "notes" to draft.notes.trim().take(300),
                        "recordedByRole" to recordedByRole.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = db.collection("stakeholder_notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "createdByUid" to uid,
                        "memberUids" to listOf(uid),
                        "sourceType" to NotificationSourceType.EMPLOYEE.name,
                        "sourceId" to empRef.id,
                        "targetRoles" to listOf(StaffRole.HR.name, StaffRole.MANAJEMEN.name),
                        "ccRoles" to emptyList<String>(),
                        "targetLevels" to emptyList<String>(),
                        "channel" to NotificationChannel.IN_APP_ALERT.name,
                        "title" to "Karyawan ${draft.direction.label}: $empName",
                        "message" to "$empName tercatat ${draft.direction.label} pada jam $timeText${if (draft.notes.isNotBlank()) " (${draft.notes.trim()})" else ""}.".take(1000),
                        "recipientContact" to "",
                        "acknowledged" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(drafts.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeNotification(notifId: String): Result<Unit> {
        val path = "stakeholder_notifications/$notifId"
        return try {
            requireUserId()
            require(notifId.isNotBlank())
            db.collection("stakeholder_notifications").document(notifId)
                .update(
                    mapOf(
                        "acknowledged" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
