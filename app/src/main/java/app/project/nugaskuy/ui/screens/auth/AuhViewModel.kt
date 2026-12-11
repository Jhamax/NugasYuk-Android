package app.project.nugaskuy.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.entity.UserEntity
import app.project.nugaskuy.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    companion object {
        const val MAX_NAMA_LENGTH = 45
        const val MIN_NIM_LENGTH = 8
        const val MAX_NIM_LENGTH = 15
        const val MIN_PASSWORD_LENGTH = 6
        const val MAX_PASSWORD_LENGTH = 32

        const val GUEST_NIM = "0000000000"
        const val GUEST_EMAIL = "tamu@nugasyuk.local"
        private const val GUEST_PASS = "tamu12345"
    }

    val loggedInUserId: StateFlow<Int?> = authRepository.loggedInUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedAccounts: StateFlow<List<UserEntity>> = authRepository.getAllUsers()
        .map { users -> users.filter { it.email != GUEST_EMAIL } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(identifier: String, password: String) {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Email/NIM dan Password wajib diisi")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.login(cleanId, password)
            _uiState.value = result.fold(
                onSuccess = { AuthUiState(isSuccess = true) },
                onFailure = { AuthUiState(errorMessage = it.message) }
            )
        }
    }

    fun loginWithBiometricVerifiedAccount(userId: Int) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.loginWithUserId(userId)
            _uiState.value = result.fold(
                onSuccess = { AuthUiState(isSuccess = true) },
                onFailure = { AuthUiState(errorMessage = it.message) }
            )
        }
    }

    fun setBiometricError(message: String) {
        _uiState.value = AuthUiState(errorMessage = message)
    }

    fun loginAsGuest() {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val loginResult = authRepository.login(GUEST_EMAIL, GUEST_PASS)
            if (loginResult.isSuccess) {
                _uiState.value = AuthUiState(isSuccess = true)
            } else {
                val registerResult = authRepository.register(
                    namaLengkap = "Mahasiswa Tamu",
                    nim = GUEST_NIM,
                    email = GUEST_EMAIL,
                    password = GUEST_PASS
                )
                _uiState.value = registerResult.fold(
                    onSuccess = { AuthUiState(isSuccess = true) },
                    onFailure = { AuthUiState(errorMessage = it.message ?: "Gagal masuk sebagai tamu") }
                )
            }
        }
    }

    fun register(
        namaLengkap: String,
        nim: String,
        email: String,
        password: String,
        konfirmasiPassword: String
    ) {
        val cleanNama = namaLengkap.trim()
        val cleanNim = nim.trim()
        val cleanEmail = email.trim()

        if (cleanNama.isBlank() || cleanNim.isBlank() || cleanEmail.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Semua kolom wajib diisi")
            return
        }
        if (cleanNama.length > MAX_NAMA_LENGTH) {
            _uiState.value = AuthUiState(errorMessage = "Nama lengkap maksimal $MAX_NAMA_LENGTH karakter")
            return
        }
        if (!cleanNim.all { it.isDigit() } || cleanNim.length !in MIN_NIM_LENGTH..MAX_NIM_LENGTH) {
            _uiState.value = AuthUiState(errorMessage = "NIM harus berupa $MIN_NIM_LENGTH–$MAX_NIM_LENGTH digit angka")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.value = AuthUiState(errorMessage = "Format email tidak valid")
            return
        }
        if (password.length !in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) {
            _uiState.value = AuthUiState(
                errorMessage = "Password harus $MIN_PASSWORD_LENGTH–$MAX_PASSWORD_LENGTH karakter"
            )
            return
        }
        if (password != konfirmasiPassword) {
            _uiState.value = AuthUiState(errorMessage = "Konfirmasi password tidak cocok")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.register(cleanNama, cleanNim, cleanEmail, password)
            _uiState.value = result.fold(
                onSuccess = { AuthUiState(isSuccess = true) },
                onFailure = { AuthUiState(errorMessage = it.message) }
            )
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState()
    }
}