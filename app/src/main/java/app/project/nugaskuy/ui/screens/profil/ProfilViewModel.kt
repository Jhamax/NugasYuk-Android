package app.project.nugaskuy.ui.screens.profil

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.LocalMediaStorage
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.UserEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.data.repository.AuthRepository
import app.project.nugaskuy.ui.screens.auth.AuthViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * State utama untuk seluruh layar di fitur Profil & Pengaturan.
 */
data class ProfilUiState(
    val user: UserEntity? = null,
    val isDarkMode: Boolean = false,
    val unreadNotifCount: Int = 0,
    val notifTenggatTugas: Boolean = true,
    val notifTugasSelesai: Boolean = true,
    val notifFokusPomodoro: Boolean = true,
    val notifGetarPerangkat: Boolean = true
)

/**
 * State khusus untuk form Edit Profil (loading, error, dan sukses).
 */
data class EditProfilActionState(
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * State khusus untuk proses Hapus Akun Permanen / Reset Akun Tamu.
 */
data class DeleteAccountActionState(
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val produktifDao: ProduktifDao
) : ViewModel() {

    companion object {
        const val DELETE_ACCOUNT_PHRASE = "SAYA INGIN MENGHAPUS AKUN SECARA PERMANEN"
        const val RESET_GUEST_PHRASE = "SAYA INGIN MERESET DATA AKUN TAMU"
    }

    private val notifPrefsFlow: Flow<List<Boolean>> = combine(
        sessionManager.notifTenggatTugas,
        sessionManager.notifTugasSelesai,
        sessionManager.notifFokusPomodoro,
        sessionManager.notifGetarPerangkat
    ) { tenggat, selesai, pomodoro, getar ->
        listOf(tenggat, selesai, pomodoro, getar)
    }

    val uiState: StateFlow<ProfilUiState> = combine(
        sessionManager.loggedInUserId,
        sessionManager.isDarkMode,
        notifPrefsFlow
    ) { userId, isDark, notifPrefs ->
        Triple(userId, isDark, notifPrefs)
    }.flatMapLatest { (userId, isDark, notifPrefs) ->
        if (userId == null) {
            flowOf(
                ProfilUiState(
                    isDarkMode = isDark,
                    notifTenggatTugas = notifPrefs[0],
                    notifTugasSelesai = notifPrefs[1],
                    notifFokusPomodoro = notifPrefs[2],
                    notifGetarPerangkat = notifPrefs[3]
                )
            )
        } else {
            combine(
                authRepository.getUserById(userId),
                produktifDao.getUnreadNotifikasiCount(userId)
            ) { user, unreadCount ->
                ProfilUiState(
                    user = user,
                    isDarkMode = isDark,
                    unreadNotifCount = unreadCount,
                    notifTenggatTugas = notifPrefs[0],
                    notifTugasSelesai = notifPrefs[1],
                    notifFokusPomodoro = notifPrefs[2],
                    notifGetarPerangkat = notifPrefs[3]
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfilUiState()
    )

    private val _editState = MutableStateFlow(EditProfilActionState())
    val editState: StateFlow<EditProfilActionState> = _editState.asStateFlow()

    private val _deleteState = MutableStateFlow(DeleteAccountActionState())
    val deleteState: StateFlow<DeleteAccountActionState> = _deleteState.asStateFlow()

    // --- TOGGLE PREFERENSI ---

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setDarkMode(enabled)
        }
    }

    fun toggleNotifTenggatTugas(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setNotifTenggatTugas(enabled)
        }
    }

    fun toggleNotifTugasSelesai(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setNotifTugasSelesai(enabled)
        }
    }

    fun toggleNotifFokusPomodoro(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setNotifFokusPomodoro(enabled)
        }
    }

    fun toggleNotifGetarPerangkat(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setNotifGetarPerangkat(enabled)
        }
    }

    // --- SIMPAN PERUBAHAN EDIT PROFIL ---

    fun updateProfil(
        context: Context,
        namaLengkap: String,
        newPassword: String,
        confirmPassword: String,
        selectedPhotoUri: Uri?
    ) {
        val currentUser = uiState.value.user
        if (currentUser == null) {
            _editState.value = EditProfilActionState(errorMessage = "Sesi pengguna tidak ditemukan")
            return
        }

        val trimmedName = namaLengkap.trim()
        if (trimmedName.isBlank()) {
            _editState.value = EditProfilActionState(errorMessage = "Nama lengkap tidak boleh kosong")
            return
        }
        if (trimmedName.length > AuthViewModel.MAX_NAMA_LENGTH) {
            _editState.value = EditProfilActionState(
                errorMessage = "Nama lengkap maksimal ${AuthViewModel.MAX_NAMA_LENGTH} karakter"
            )
            return
        }

        val isChangingPassword = newPassword.isNotBlank() || confirmPassword.isNotBlank()
        if (isChangingPassword) {
            if (newPassword.length !in AuthViewModel.MIN_PASSWORD_LENGTH..AuthViewModel.MAX_PASSWORD_LENGTH) {
                _editState.value = EditProfilActionState(
                    errorMessage = "Kata sandi baru harus ${AuthViewModel.MIN_PASSWORD_LENGTH}–${AuthViewModel.MAX_PASSWORD_LENGTH} karakter"
                )
                return
            }
            if (newPassword != confirmPassword) {
                _editState.value = EditProfilActionState(errorMessage = "Konfirmasi kata sandi tidak cocok")
                return
            }
        }

        viewModelScope.launch {
            _editState.value = EditProfilActionState(isSaving = true)

            val savedPhotoPath: String? = if (selectedPhotoUri != null) {
                withContext(Dispatchers.IO) {
                    LocalMediaStorage.saveProfilePhoto(context, selectedPhotoUri)
                }
            } else {
                currentUser.fotoUri
            }

            val result = authRepository.updateProfile(
                userId = currentUser.id,
                namaLengkap = trimmedName,
                newPassword = if (isChangingPassword) newPassword else null,
                fotoUri = savedPhotoPath
            )

            _editState.value = result.fold(
                onSuccess = {
                    EditProfilActionState(successMessage = "Perubahan profil berhasil disimpan")
                },
                onFailure = {
                    EditProfilActionState(errorMessage = it.message ?: "Gagal menyimpan perubahan")
                }
            )
        }
    }

    fun resetEditState() {
        _editState.value = EditProfilActionState()
    }

    // --- HAPUS AKUN PERMANEN / RESET AKUN TAMU ---

    fun deleteCurrentAccountPermanently(
        confirmationInput: String,
        onAccountDeleted: () -> Unit
    ) {
        val currentUser = uiState.value.user
        if (currentUser == null) {
            _deleteState.value = DeleteAccountActionState(errorMessage = "Sesi pengguna tidak ditemukan")
            return
        }

        val isGuest = currentUser.email == AuthViewModel.GUEST_EMAIL
        val expectedPhrase = if (isGuest) RESET_GUEST_PHRASE else DELETE_ACCOUNT_PHRASE

        if (confirmationInput.trim() != expectedPhrase) {
            _deleteState.value = DeleteAccountActionState(
                errorMessage = "Ketik kalimat konfirmasi dengan tepat sesuai instruksi"
            )
            return
        }

        viewModelScope.launch {
            _deleteState.value = DeleteAccountActionState(isDeleting = true)

            try {
                withContext(Dispatchers.IO) {
                    val userId = currentUser.id

                    // 1. Bersihkan file media lokal milik user (foto profil, logo kelas, lampiran catatan)
                    currentUser.fotoUri?.let { path ->
                        runCatching { File(path).takeIf { it.exists() }?.delete() }
                    }

                    produktifDao.getKelasByUserSync(userId).forEach { kelas ->
                        kelas.logoUri?.let { path ->
                            runCatching { File(path).takeIf { it.exists() }?.delete() }
                        }
                    }

                    produktifDao.getCatatanByUserSync(userId).forEach { catatan ->
                        catatan.imageUris.split("|").filter { it.isNotBlank() }.forEach { path ->
                            runCatching { File(path).takeIf { it.exists() }?.delete() }
                        }
                        catatan.fileAttachments.split("|").filter { it.isNotBlank() }.forEach { entry ->
                            val filePath = entry.substringAfter("::", "")
                            if (filePath.isNotBlank()) {
                                runCatching { File(filePath).takeIf { it.exists() }?.delete() }
                            }
                        }
                    }

                    // 2. Hapus seluruh data produktivitas milik user di Room Database
                    produktifDao.deleteAllNotifikasi(userId)
                    produktifDao.deleteAllFocusSessions(userId)
                    produktifDao.deleteAllCatatanByUser(userId)
                    produktifDao.deleteAllTugasByUser(userId)
                    produktifDao.deleteAllKelasByUser(userId)

                    // 3. Reset status tutorial untuk userId ini
                    sessionManager.setHasSeenTutorial(userId, false)
                }

                // 4. Hapus akun dari tabel users & bersihkan sesi login
                val deleteResult = authRepository.deleteAccount(currentUser.id)
                if (deleteResult.isSuccess) {
                    _deleteState.value = DeleteAccountActionState()
                    onAccountDeleted()
                } else {
                    _deleteState.value = DeleteAccountActionState(
                        errorMessage = deleteResult.exceptionOrNull()?.message ?: "Gagal menghapus akun"
                    )
                }
            } catch (e: Exception) {
                _deleteState.value = DeleteAccountActionState(
                    errorMessage = e.message ?: "Terjadi kesalahan saat menghapus akun"
                )
            }
        }
    }

    fun resetDeleteState() {
        _deleteState.value = DeleteAccountActionState()
    }

    // --- LOGOUT ---

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}