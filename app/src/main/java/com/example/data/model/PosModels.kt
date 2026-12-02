package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StaffRole(val label: String, val shortLabel: String, val description: String) {
    SATPAM("Satpam", "Satpam", "Patroli QR, input tamu, paket & karyawan"),
    GENERAL_AFFAIR("General Affair (GA)", "GA", "Pantau laporan catatan patroli, paket & tamu"),
    HR("Tim HR", "HR", "Pantau absensi keluar-masuk karyawan & kemitraan"),
    CUSTOMER_CARE("Customer Care / Resepsionis", "Cust. Care", "Input tamu & terima tembusan kedatangan"),
    ASRAMA("Kepala / Pembina Asrama", "Asrama", "Pantau paket masuk & serah terima asrama"),
    MANAJEMEN("Manajemen SMART", "Manajemen", "Pantau analitik, tamu penting & laporan penuh"),
    KEPALA_SEKOLAH("Kepala Sekolah", "Kepsek", "Terima notifikasi tamu jenjang PAUD/SD/SMP/SMA"),
    ADMIN_KEUANGAN("Admin Keuangan / BOS", "Keuangan", "Terima notifikasi BOS & urusan pembayaran");

    fun canInputGatehouse(): Boolean = this == SATPAM || this == CUSTOMER_CARE || this == GENERAL_AFFAIR
    fun canInputGuest(): Boolean = this == SATPAM || this == CUSTOMER_CARE || this == GENERAL_AFFAIR
    fun canAccessFullAnalytics(): Boolean =
        this == GENERAL_AFFAIR || this == HR || this == CUSTOMER_CARE || this == MANAJEMEN
    fun canMonitorPackages(): Boolean =
        this == SATPAM || this == GENERAL_AFFAIR || this == ASRAMA || this == MANAJEMEN

    companion object {
        fun fromRaw(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: SATPAM
    }
}

enum class SchoolLevel(val label: String) {
    PAUD("PAUD"),
    SD("SD"),
    SMP("SMP"),
    SMA("SMA");

    companion object {
        fun fromRaw(raw: String?): SchoolLevel? = entries.firstOrNull { it.name == raw }
    }
}

enum class PatrolStatus(val label: String) {
    AMAN_TERKENDALI("Aman Terkendali"),
    ADA_CATATAN("Ada Catatan");

    companion object {
        fun fromRaw(raw: String?): PatrolStatus =
            entries.firstOrNull { it.name == raw } ?: AMAN_TERKENDALI
    }
}

enum class PackageStatus(val label: String) {
    DI_POS_SATPAM("Masih di Pos Satpam"),
    SUDAH_DIAMBIL("Sudah Diambil");

    companion object {
        fun fromRaw(raw: String?): PackageStatus =
            entries.firstOrNull { it.name == raw } ?: DI_POS_SATPAM
    }
}

enum class WaNotificationMode(val label: String) {
    OWNER_AND_GROUP("WA Pemilik + WA Grup"),
    GROUP_ONLY("WA Grup Sekolah");

    companion object {
        fun fromRaw(raw: String?): WaNotificationMode =
            entries.firstOrNull { it.name == raw } ?: GROUP_ONLY
    }
}

enum class GuestPurposeCategory(
    val code: String,
    val title: String,
    val shortTitle: String,
    val requiresLevels: Boolean
) {
    A_BOS("A", "A. BOS (Bantuan Operasional Sekolah)", "A. BOS", true),
    B_SURVEY_INFO("B", "B. Survey Sekolah, Daftar, atau Info Sekolah", "B. Survey / Info", true),
    C_KERJASAMA("C", "C. Penawaran Kerja Sama atau Kemitraan", "C. Kerja Sama", true),
    D_KEPSEK_PEMBAYARAN("D", "D. Bertemu Kepala Sekolah / Urusan Pembayaran", "D. Kepsek / Bayar", true),
    E_MANAJEMEN_SMART("E", "E. Bertemu Manajemen SMART", "E. Manajemen SMART", false);

    companion object {
        fun fromRaw(raw: String?): GuestPurposeCategory =
            entries.firstOrNull { it.name == raw } ?: B_SURVEY_INFO
    }
}

enum class EmployeeDirection(val label: String) {
    MASUK("Masuk"),
    KELUAR("Keluar");

    companion object {
        fun fromRaw(raw: String?): EmployeeDirection =
            entries.firstOrNull { it.name == raw } ?: MASUK
    }
}

enum class NotificationSourceType(val label: String) {
    PATROL("Patroli QR"),
    PACKAGE("Paket"),
    GUEST("Tamu"),
    EMPLOYEE("Karyawan");

    companion object {
        fun fromRaw(raw: String?): NotificationSourceType =
            entries.firstOrNull { it.name == raw } ?: PATROL
    }
}

enum class NotificationChannel(val label: String) {
    EMAIL_GA("Email Kepala GA"),
    WHATSAPP_OWNER_AND_GROUP("WA Pemilik & Grup"),
    WHATSAPP_GROUP("WhatsApp Grup"),
    IN_APP_ALERT("Notifikasi Aplikasi");

    companion object {
        fun fromRaw(raw: String?): NotificationChannel =
            entries.firstOrNull { it.name == raw } ?: IN_APP_ALERT
    }
}

data class SchoolCheckpoint(
    val code: String,
    val name: String,
    val areaNote: String
)

object SchoolCheckpoints {
    val defaults = listOf(
        SchoolCheckpoint("QR-GERBANG-UTAMA", "Pos Gerbang Utama", "Akses keluar-masuk tamu & kendaraan"),
        SchoolCheckpoint("QR-ASRAMA-PUTRA", "Gedung Asrama Putra", "Area kamar, koridor & gerbang asrama putra"),
        SchoolCheckpoint("QR-ASRAMA-PUTRI", "Gedung Asrama Putri", "Area kamar, koridor & gerbang asrama putri"),
        SchoolCheckpoint("QR-GEDUNG-PAUD-SD", "Gedung PAUD & SD", "Ruang kelas PAUD-SD & taman bermain"),
        SchoolCheckpoint("QR-GEDUNG-SMP-SMA", "Gedung SMP & SMA", "Lab komputer, ruang kelas & lorong utama"),
        SchoolCheckpoint("QR-PARKIR-BELAKANG", "Area Parkir & Belakang", "Parkiran motor/mobil & pagar keliling belakang")
    )

    fun resolveCheckpoint(scannedRaw: String): SchoolCheckpoint {
        val cleaned = scannedRaw.trim()
        val matched = defaults.firstOrNull {
            it.code.equals(cleaned, ignoreCase = true) ||
                cleaned.contains(it.code, ignoreCase = true)
        }
        return matched ?: SchoolCheckpoint(
            code = cleaned.take(60).ifBlank { "QR-TITIK-LAIN" },
            name = cleaned.removePrefix("QR-").replace("-", " ").ifBlank { "Titik Patroli Sekolah" }.take(100),
            areaNote = "Titik QR hasil pindai kamera"
        )
    }
}

data class GuestRoutingResult(
    val targetRoles: List<StaffRole>,
    val ccRoles: List<StaffRole>
)

object GuestRoutingEngine {
    fun route(category: GuestPurposeCategory): GuestRoutingResult = when (category) {
        GuestPurposeCategory.A_BOS -> GuestRoutingResult(
            targetRoles = listOf(StaffRole.ADMIN_KEUANGAN, StaffRole.KEPALA_SEKOLAH),
            ccRoles = listOf(StaffRole.CUSTOMER_CARE, StaffRole.MANAJEMEN)
        )
        GuestPurposeCategory.B_SURVEY_INFO -> GuestRoutingResult(
            targetRoles = listOf(StaffRole.KEPALA_SEKOLAH),
            ccRoles = listOf(StaffRole.CUSTOMER_CARE)
        )
        GuestPurposeCategory.C_KERJASAMA -> GuestRoutingResult(
            targetRoles = listOf(StaffRole.GENERAL_AFFAIR, StaffRole.HR, StaffRole.KEPALA_SEKOLAH),
            ccRoles = listOf(StaffRole.CUSTOMER_CARE, StaffRole.MANAJEMEN)
        )
        GuestPurposeCategory.D_KEPSEK_PEMBAYARAN -> GuestRoutingResult(
            targetRoles = listOf(StaffRole.ADMIN_KEUANGAN, StaffRole.KEPALA_SEKOLAH),
            ccRoles = listOf(StaffRole.CUSTOMER_CARE, StaffRole.MANAJEMEN)
        )
        GuestPurposeCategory.E_MANAJEMEN_SMART -> GuestRoutingResult(
            targetRoles = listOf(StaffRole.MANAJEMEN),
            ccRoles = listOf(StaffRole.CUSTOMER_CARE)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val whatsappNumber: String = "",
    val gaHeadEmail: String = "kepala.ga@sekolahsmart.sch.id",
    val waGroupInviteUrl: String = "",
    val activeRole: String = StaffRole.SATPAM.name,
    val assignedLevels: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): StaffRole = StaffRole.fromRaw(activeRole)
    fun levelEnums(): List<SchoolLevel> = assignedLevels.mapNotNull { SchoolLevel.fromRaw(it) }
}

@Keep
@IgnoreExtraProperties
data class PatrolLog(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val checkpointCode: String = "",
    val checkpointName: String = "",
    val status: String = PatrolStatus.AMAN_TERKENDALI.name,
    val chronology: String = "",
    val photoBase64: String? = null,
    val reporterName: String = "",
    val reporterWa: String = "",
    val gaEmailTarget: String = "",
    val emailDispatched: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): PatrolStatus = PatrolStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class PackageRecord(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val senderFrom: String = "",
    val recipientName: String = "",
    val recipientWa: String = "",
    val waNotificationMode: String = WaNotificationMode.GROUP_ONLY.name,
    val status: String = PackageStatus.DI_POS_SATPAM.name,
    val pickedUpBy: String = "",
    val handoverPhotoBase64: String? = null,
    val recordedByRole: String = StaffRole.SATPAM.name,
    @ServerTimestamp val pickedUpAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): PackageStatus = PackageStatus.fromRaw(status)
    fun waModeEnum(): WaNotificationMode = WaNotificationMode.fromRaw(waNotificationMode)
}

@Keep
@IgnoreExtraProperties
data class GuestLog(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val guestName: String = "",
    val vehicleInfo: String = "",
    val originFrom: String = "",
    val purposeCategory: String = GuestPurposeCategory.B_SURVEY_INFO.name,
    val schoolLevels: List<String> = emptyList(),
    val purposeDetail: String = "",
    val importantGuest: Boolean = false,
    val visitDateMillis: Long = 0L,
    val recordedByRole: String = StaffRole.SATPAM.name,
    val targetRoles: List<String> = emptyList(),
    val ccRoles: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GuestPurposeCategory = GuestPurposeCategory.fromRaw(purposeCategory)
    fun levelEnums(): List<SchoolLevel> = schoolLevels.mapNotNull { SchoolLevel.fromRaw(it) }
}

@Keep
@IgnoreExtraProperties
data class EmployeeLog(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val employeeName: String = "",
    val direction: String = EmployeeDirection.MASUK.name,
    val eventTimeText: String = "",
    val eventTimeMillis: Long = 0L,
    val notes: String = "",
    val recordedByRole: String = StaffRole.SATPAM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun directionEnum(): EmployeeDirection = EmployeeDirection.fromRaw(direction)
}

@Keep
@IgnoreExtraProperties
data class StakeholderNotification(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val sourceType: String = NotificationSourceType.PATROL.name,
    val sourceId: String = "",
    val targetRoles: List<String> = emptyList(),
    val ccRoles: List<String> = emptyList(),
    val targetLevels: List<String> = emptyList(),
    val channel: String = NotificationChannel.IN_APP_ALERT.name,
    val title: String = "",
    val message: String = "",
    val recipientContact: String = "",
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun sourceEnum(): NotificationSourceType = NotificationSourceType.fromRaw(sourceType)
    fun channelEnum(): NotificationChannel = NotificationChannel.fromRaw(channel)
}
