package com.kel3.nugasyuk.ui.screens.profil

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kel3.nugasyuk.data.local.LocalMediaStorage
import com.kel3.nugasyuk.data.local.dao.ProduktifDao
import com.kel3.nugasyuk.data.local.entity.UserEntity
import com.kel3.nugasyuk.data.preferences.SessionManager
import com.kel3.nugasyuk.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * State utama untuk seluruh layar di fitur Profil & Pengaturan.
 */
data class ProfilUiState(
    val user: UserEntity? = null,
    val isDarkMode: Boolean = false,
    val unreadNotifCount: Int = 0,
    // Preferensi Notifikasi (terhubung ke TaskNotificationHelper & PomodoroFeedbackManager)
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

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val produktifDao: ProduktifDao
) : ViewModel() {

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

        val isChangingPassword = newPassword.isNotBlank() || confirmPassword.isNotBlank()
        if (isChangingPassword) {
            if (newPassword.length < 6) {
                _editState.value = EditProfilActionState(errorMessage = "Kata sandi baru minimal 6 karakter")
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

    // --- LOGOUT ---

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}