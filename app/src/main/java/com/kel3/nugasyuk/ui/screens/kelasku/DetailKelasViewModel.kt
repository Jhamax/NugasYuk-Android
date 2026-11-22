package com.kel3.nugasyuk.ui.screens.kelasku

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kel3.nugasyuk.data.local.dao.ProduktifDao
import com.kel3.nugasyuk.data.local.entity.CatatanEntity
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailKelasUiState(
    val kelas: KelasEntity? = null,
    val isDarkMode: Boolean = false,
    val tugasList: List<TugasEntity> = emptyList(),
    val catatanList: List<CatatanEntity> = emptyList(),
    val progressPercent: Int = 0,
    val isDeleted: Boolean = false
)

@HiltViewModel
class DetailKelasViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val produktifDao: ProduktifDao,
    sessionManager: SessionManager
) : ViewModel() {

    private val kelasId: Int = savedStateHandle.get<Int>("kelasId") ?: 0
    private val _isDeleted = MutableStateFlow(false)

    val uiState: StateFlow<DetailKelasUiState> = combine(
        produktifDao.getKelasById(kelasId),
        produktifDao.getTugasByKelas(kelasId),
        produktifDao.getCatatanByKelas(kelasId),
        sessionManager.isDarkMode,
        _isDeleted
    ) { kelas, tugas, catatan, isDark, deleted ->
        val selesai = tugas.count { it.isSelesai }
        val persen = if (tugas.isEmpty()) 0 else (selesai * 100) / tugas.size
        DetailKelasUiState(
            kelas = kelas,
            isDarkMode = isDark,
            tugasList = tugas,
            catatanList = catatan,
            progressPercent = persen,
            isDeleted = deleted
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailKelasUiState())

    fun tambahTugas(judul: String, deskripsi: String, prioritas: String, deadlineMillis: Long) {
        val uid = uiState.value.kelas?.userId ?: return
        if (judul.isBlank()) return
        viewModelScope.launch {
            produktifDao.insertTugas(
                TugasEntity(
                    userId = uid,
                    kelasId = kelasId,
                    judulTugas = judul.trim(),
                    deskripsi = deskripsi.trim(),
                    prioritas = prioritas,
                    deadlineTimestamp = deadlineMillis
                )
            )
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

    fun hapusTugas(tugas: TugasEntity) {
        viewModelScope.launch { produktifDao.deleteTugas(tugas) }
    }

    fun simpanCatatan(existing: CatatanEntity?, judul: String, isi: String) {
        val uid = uiState.value.kelas?.userId ?: return
        if (judul.isBlank() || isi.isBlank()) return
        viewModelScope.launch {
            if (existing == null) {
                produktifDao.insertCatatan(
                    CatatanEntity(
                        userId = uid,
                        kelasId = kelasId,
                        judulCatatan = judul.trim(),
                        isiCatatan = isi.trim()
                    )
                )
            } else {
                produktifDao.updateCatatan(
                    existing.copy(judulCatatan = judul.trim(), isiCatatan = isi.trim())
                )
            }
        }
    }

    fun hapusCatatan(catatan: CatatanEntity) {
        viewModelScope.launch { produktifDao.deleteCatatan(catatan) }
    }

    fun toggleStatusKelas() {
        val kelas = uiState.value.kelas ?: return
        viewModelScope.launch {
            produktifDao.updateKelas(kelas.copy(isAktif = !kelas.isAktif))
        }
    }

    fun hapusKelas() {
        val kelas = uiState.value.kelas ?: return
        viewModelScope.launch {
            produktifDao.deleteKelas(kelas)
            _isDeleted.value = true
        }
    }
}