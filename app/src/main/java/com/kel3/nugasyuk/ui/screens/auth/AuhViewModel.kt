package com.kel3.nugasyuk.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kel3.nugasyuk.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val loggedInUserId: StateFlow<Int?> = authRepository.loggedInUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(identifier: String, password: String) {
        if (identifier.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Email/NIM dan Password wajib diisi")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.login(identifier, password)
            _uiState.value = result.fold(
                onSuccess = { AuthUiState(isSuccess = true) },
                onFailure = { AuthUiState(errorMessage = it.message) }
            )
        }
    }

    fun register(
        namaLengkap: String,
        nim: String,
        email: String,
        password: String,
        konfirmasiPassword: String
    ) {
        if (namaLengkap.isBlank() || nim.isBlank() || email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Semua kolom wajib diisi")
            return
        }
        if (password.length < 6) {
            _uiState.value = AuthUiState(errorMessage = "Password minimal 6 karakter")
            return
        }
        if (password != konfirmasiPassword) {
            _uiState.value = AuthUiState(errorMessage = "Konfirmasi password tidak cocok")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val result = authRepository.register(namaLengkap, nim, email, password)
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