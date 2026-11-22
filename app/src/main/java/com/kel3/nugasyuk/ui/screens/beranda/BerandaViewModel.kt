package com.kel3.nugasyuk.ui.screens.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kel3.nugasyuk.data.local.dao.ProduktifDao
import com.kel3.nugasyuk.data.local.dao.UserDao
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KelasWithProgress(
    val kelas: KelasEntity,
    val progressPercent: Int // 0 - 100
)

data class BerandaUiState(
    val namaUser: String = "Mahasiswa",
    val isDarkMode: Boolean = false,
    val streakHari: Int = 0,
    val tugasSelesaiCount: Int = 0,
    val totalTugasCount: Int = 0,
    val daftarKelas: List<KelasWithProgress> = emptyList(),
    val deadlineMendesak: List<TugasEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BerandaViewModel @Inject constructor(
    private val userDao: UserDao,
    private val produktifDao: ProduktifDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    val uiState: StateFlow<BerandaUiState> = sessionManager.loggedInUserId
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(BerandaUiState())
            } else {
                combine(
                    userDao.getUserById(userId),
                    produktifDao.getKelasByUser(userId),
                    produktifDao.getTugasByUser(userId),
                    sessionManager.isDarkMode
                ) { user, kelasList, tugasList, isDark ->
                    if (user == null) {
                        viewModelScope.launch { sessionManager.clearSession() }
                    }

                    val namaDepan = user?.namaLengkap
                        ?.trim()
                        ?.split("\\s+".toRegex())
                        ?.firstOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: "Mahasiswa"

                    val selesai = tugasList.count { it.isSelesai }
                    val total = tugasList.size

                    val kelasProgress = kelasList.map { kelas ->
                        val tugasKelas = tugasList.filter { it.kelasId == kelas.id }
                        val persen = if (tugasKelas.isEmpty()) 0 else {
                            (tugasKelas.count { it.isSelesai } * 100) / tugasKelas.size
                        }
                        KelasWithProgress(kelas, persen)
                    }

                    val mendesak = tugasList.filter { !it.isSelesai }.take(5)

                    BerandaUiState(
                        namaUser = namaDepan,
                        isDarkMode = isDark,
                        streakHari = if (selesai > 0) 1 else 0,
                        tugasSelesaiCount = selesai,
                        totalTugasCount = total,
                        daftarKelas = kelasProgress,
                        deadlineMendesak = mendesak
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BerandaUiState())

    fun toggleDarkMode() {
        viewModelScope.launch {
            sessionManager.setDarkMode(!uiState.value.isDarkMode)
        }
    }

    fun toggleTugasSelesai(tugas: TugasEntity) {
        viewModelScope.launch {
            val next = !tugas.isSelesai
            produktifDao.updateStatusTugas(
                tugasId = tugas.id,
                isSelesai = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        }
    }
}