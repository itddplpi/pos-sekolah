package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BatchSubmitOutcome
import com.example.data.firebase.EmployeeDraft
import com.example.data.firebase.GuestDraft
import com.example.data.firebase.PackageDraft
import com.example.data.firebase.PatrolSubmitResult
import com.example.data.firebase.PosRepository
import com.example.data.model.EmployeeLog
import com.example.data.model.GuestLog
import com.example.data.model.PackageRecord
import com.example.data.model.PatrolLog
import com.example.data.model.PatrolStatus
import com.example.data.model.SchoolLevel
import com.example.data.model.StaffRole
import com.example.data.model.StakeholderNotification
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PostSubmitAction {
    data class PatrolGaEmailAlert(
        val patrolId: String,
        val gaEmail: String,
        val checkpointName: String,
        val summaryBody: String
    ) : PostSubmitAction

    data class WhatsAppDispatch(
        val title: String,
        val subtitle: String,
        val ownerTargets: List<Pair<String, String>>,
        val groupMessages: List<String>
    ) : PostSubmitAction

    data class SimpleSuccess(val message: String) : PostSubmitAction
}

class PosViewModel(
    private val repository: PosRepository,
    private val currentUserId: String,
    private val userEmail: String,
    private val userDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile().toUiState("profil pengguna")

    val patrolLogsState: StateFlow<UiState<List<PatrolLog>>> =
        repository.observePatrolLogs().toUiState("laporan patroli")

    val packagesState: StateFlow<UiState<List<PackageRecord>>> =
        repository.observePackages().toUiState("data paket")

    val guestLogsState: StateFlow<UiState<List<GuestLog>>> =
        repository.observeGuestLogs().toUiState("data tamu")

    val employeeLogsState: StateFlow<UiState<List<EmployeeLog>>> =
        repository.observeEmployeeLogs().toUiState("log karyawan")

    val notificationsState: StateFlow<UiState<List<StakeholderNotification>>> =
        repository.observeNotifications().toUiState("notifikasi")

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _postSubmitAction = MutableStateFlow<PostSubmitAction?>(null)
    val postSubmitAction: StateFlow<PostSubmitAction?> = _postSubmitAction.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName, userEmail)
        }
    }

    fun clearFeedbackMessage() {
        _feedbackMessage.value = null
    }

    fun clearPostSubmitAction() {
        _postSubmitAction.value = null
    }

    fun switchRole(role: StaffRole, currentProfile: UserProfile?) {
        val profile = currentProfile ?: return
        viewModelScope.launch {
            val res = repository.updateUserProfile(
                displayName = profile.displayName.ifBlank { userDisplayName },
                whatsappNumber = profile.whatsappNumber,
                gaHeadEmail = profile.gaHeadEmail,
                waGroupInviteUrl = profile.waGroupInviteUrl,
                activeRole = role,
                assignedLevels = profile.levelEnums()
            )
            res.onSuccess {
                _feedbackMessage.value = "Peran aktif diubah ke: ${role.label}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal mengubah peran."
            }
        }
    }

    fun saveSettings(
        displayName: String,
        whatsappNumber: String,
        gaHeadEmail: String,
        waGroupInviteUrl: String,
        activeRole: StaffRole,
        assignedLevels: List<SchoolLevel>
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = repository.updateUserProfile(
                displayName = displayName,
                whatsappNumber = whatsappNumber,
                gaHeadEmail = gaHeadEmail,
                waGroupInviteUrl = waGroupInviteUrl,
                activeRole = activeRole,
                assignedLevels = assignedLevels
            )
            _isSubmitting.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pengaturan akun & integrasi berhasil disimpan."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan pengaturan."
            }
        }
    }

    fun submitPatrol(
        checkpointCode: String,
        checkpointName: String,
        status: PatrolStatus,
        chronology: String,
        photoBase64: String?,
        profile: UserProfile?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result: Result<PatrolSubmitResult> = repository.submitPatrolLog(
                checkpointCode = checkpointCode,
                checkpointName = checkpointName,
                status = status,
                chronology = chronology,
                photoBase64 = photoBase64,
                profile = profile
            )
            _isSubmitting.value = false
            result.onSuccess { outcome ->
                onDone()
                if (outcome.requiresGaEmail) {
                    _postSubmitAction.value = PostSubmitAction.PatrolGaEmailAlert(
                        patrolId = outcome.patrolId,
                        gaEmail = outcome.gaEmailTarget,
                        checkpointName = checkpointName,
                        summaryBody = outcome.summaryText
                    )
                } else {
                    _postSubmitAction.value = PostSubmitAction.SimpleSuccess(
                        "Laporan patroli Aman Terkendali di $checkpointName tersimpan!"
                    )
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal mengirim laporan patroli."
            }
        }
    }

    fun markPatrolEmailDispatched(patrolId: String) {
        viewModelScope.launch {
            repository.markPatrolEmailDispatched(patrolId)
        }
    }

    fun submitPackages(
        drafts: List<PackageDraft>,
        recordedByRole: StaffRole,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result: Result<BatchSubmitOutcome> = repository.submitPackagesBatch(drafts, recordedByRole)
            _isSubmitting.value = false
            result.onSuccess { outcome ->
                onDone()
                val ownerCount = outcome.waOwnerTargets.size
                val groupCount = outcome.waGroupMessages.size
                _postSubmitAction.value = PostSubmitAction.WhatsAppDispatch(
                    title = "${outcome.savedCount} Paket Tercatat di Pos Satpam",
                    subtitle = if (ownerCount > 0) {
                        "Siap kirim notifikasi ke $ownerCount WA pemilik paket & $groupCount pesan WA Grup Sekolah."
                    } else {
                        "Nomor WA pemilik kosong — siap kirim otomatis ke WA Grup Sekolah."
                    },
                    ownerTargets = outcome.waOwnerTargets,
                    groupMessages = outcome.waGroupMessages
                )
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan data paket."
            }
        }
    }

    fun handoverPackage(
        pkg: PackageRecord,
        pickedUpBy: String,
        handoverPhotoBase64: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.handoverPackage(pkg, pickedUpBy, handoverPhotoBase64)
            _isSubmitting.value = false
            result.onSuccess {
                onDone()
                _feedbackMessage.value = "Serah terima paket untuk ${pkg.recipientName} kepada $pickedUpBy tercatat!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal memperbarui serah terima paket."
            }
        }
    }

    fun submitGuests(
        drafts: List<GuestDraft>,
        recordedByRole: StaffRole,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitGuestsBatch(drafts, recordedByRole)
            _isSubmitting.value = false
            result.onSuccess { outcome ->
                onDone()
                if (outcome.waGroupMessages.isNotEmpty()) {
                    _postSubmitAction.value = PostSubmitAction.WhatsAppDispatch(
                        title = "${outcome.savedCount} Tamu Berhasil Dicatat & Diteruskan",
                        subtitle = "Notifikasi stakeholder terkirim real-time. Terdapat tamu penting untuk diumumkan ke WA Grup.",
                        ownerTargets = emptyList(),
                        groupMessages = outcome.waGroupMessages
                    )
                } else {
                    _postSubmitAction.value = PostSubmitAction.SimpleSuccess(
                        "${outcome.savedCount} data tamu tersimpan dan notifikasi otomatis terkirim ke tim terkait!"
                    )
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan data tamu."
            }
        }
    }

    fun submitEmployees(
        drafts: List<EmployeeDraft>,
        recordedByRole: StaffRole,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitEmployeesBatch(drafts, recordedByRole)
            _isSubmitting.value = false
            result.onSuccess { count ->
                onDone()
                _postSubmitAction.value = PostSubmitAction.SimpleSuccess(
                    "$count catatan keluar-masuk karyawan tersimpan! Notifikasi terkirim ke Tim HR & Manajemen."
                )
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan log karyawan."
            }
        }
    }

    fun acknowledgeNotification(notifId: String) {
        viewModelScope.launch {
            repository.acknowledgeNotification(notifId)
        }
    }

    private companion object {
        const val TAG = "PosViewModel"
    }
}
