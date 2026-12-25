package app.project.nugaskuy.ui.screens.kelasku

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.notification.TaskNotificationHelper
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
    private val taskNotificationHelper: TaskNotificationHelper,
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

    fun updateKelas(
        semester: String,
        namaKelas: String,
        namaDosen: String,
        iconName: String,
        logoUri: String?,
        warnaLabel: String,
        jadwalHari: Int? = null,
        jadwalJamMulai: String? = null,
        jadwalJamSelesai: String? = null,
        ruangan: String? = null,
        reminderKelasAktif: Boolean = false
    ) {
        val current = uiState.value.kelas ?: return
        if (namaKelas.isBlank() || namaDosen.isBlank()) return
        viewModelScope.launch {
            val cleanJamMulai = jadwalJamMulai?.takeIf { it.isNotBlank() }
            val activeReminder = reminderKelasAktif && jadwalHari != null && cleanJamMulai != null
            val updated = current.copy(
                semester = semester.trim(),
                namaKelas = namaKelas.trim(),
                namaDosen = namaDosen.trim(),
                iconName = iconName,
                logoUri = logoUri,
                warnaLabel = warnaLabel,
                jadwalHari = jadwalHari,
                jadwalJamMulai = cleanJamMulai,
                jadwalJamSelesai = jadwalJamSelesai?.takeIf { it.isNotBlank() },
                ruangan = ruangan?.trim()?.takeIf { it.isNotBlank() },
                reminderKelasAktif = activeReminder
            )
            produktifDao.updateKelas(updated)

            if (updated.isAktif && updated.reminderKelasAktif) {
                taskNotificationHelper.scheduleKelasReminder(updated)
            } else {
                taskNotificationHelper.cancelKelasReminder(updated.id)
            }
        }
    }

    fun tambahTugas(
        judul: String,
        deskripsi: String,
        prioritas: String,
        deadlineMillis: Long,
        pdfUri: String? = null,
        pdfName: String? = null,
        driveUrl: String? = null,
        imageUri: String? = null
    ) {
        val kelas = uiState.value.kelas ?: return
        if (judul.isBlank()) return
        viewModelScope.launch {
            val newTugas = TugasEntity(
                userId = kelas.userId,
                kelasId = kelasId,
                judulTugas = judul.trim(),
                deskripsi = deskripsi.trim(),
                prioritas = prioritas,
                deadlineTimestamp = deadlineMillis,
                pdfUri = pdfUri?.takeIf { it.isNotBlank() },
                pdfName = pdfName?.trim()?.takeIf { it.isNotBlank() },
                driveUrl = driveUrl?.trim()?.takeIf { it.isNotBlank() },
                imageUri = imageUri?.takeIf { it.isNotBlank() }
            )
            val generatedId = produktifDao.insertTugas(newTugas).toInt()
            taskNotificationHelper.scheduleTaskReminders(
                tugas = newTugas.copy(id = generatedId),
                namaKelas = kelas.namaKelas
            )
        }
    }

    fun editTugas(
        existing: TugasEntity,
        judul: String,
        deskripsi: String,
        prioritas: String,
        deadlineMillis: Long,
        pdfUri: String? = null,
        pdfName: String? = null,
        driveUrl: String? = null,
        imageUri: String? = null
    ) {
        val namaKelas = uiState.value.kelas?.namaKelas ?: "Mata Kuliah"
        if (judul.isBlank()) return
        viewModelScope.launch {
            val updated = existing.copy(
                judulTugas = judul.trim(),
                deskripsi = deskripsi.trim(),
                prioritas = prioritas,
                deadlineTimestamp = deadlineMillis,
                pdfUri = pdfUri?.takeIf { it.isNotBlank() },
                pdfName = pdfName?.trim()?.takeIf { it.isNotBlank() },
                driveUrl = driveUrl?.trim()?.takeIf { it.isNotBlank() },
                imageUri = imageUri?.takeIf { it.isNotBlank() }
            )
            produktifDao.updateTugas(updated)
            taskNotificationHelper.scheduleTaskReminders(updated, namaKelas)
        }
    }

    fun toggleTugasSelesai(tugas: TugasEntity) {
        val namaKelas = uiState.value.kelas?.namaKelas ?: "Mata Kuliah"
        viewModelScope.launch {
            val next = !tugas.isSelesai
            val completedAt = if (next) System.currentTimeMillis() else null
            produktifDao.updateStatusTugas(
                tugasId = tugas.id,
                isSelesai = next,
                completedAt = completedAt
            )
            if (next && completedAt != null) {
                taskNotificationHelper.onTaskCompleted(tugas, namaKelas, completedAt)
            } else {
                taskNotificationHelper.scheduleTaskReminders(tugas.copy(isSelesai = false), namaKelas)
            }
        }
    }

    fun hapusTugas(tugas: TugasEntity) {
        viewModelScope.launch {
            taskNotificationHelper.cancelTaskReminders(tugas.id)
            produktifDao.deleteTugas(tugas)
        }
    }

    fun hapusCatatan(catatan: CatatanEntity) {
        viewModelScope.launch { produktifDao.deleteCatatan(catatan) }
    }

    fun toggleStatusKelas() {
        val kelas = uiState.value.kelas ?: return
        viewModelScope.launch {
            val updated = kelas.copy(isAktif = !kelas.isAktif)
            produktifDao.updateKelas(updated)
            if (updated.isAktif && updated.reminderKelasAktif) {
                taskNotificationHelper.scheduleKelasReminder(updated)
            } else {
                taskNotificationHelper.cancelKelasReminder(updated.id)
            }
        }
    }

    fun hapusKelas() {
        val kelas = uiState.value.kelas ?: return
        viewModelScope.launch {
            // 1. Batalkan alarm pengingat kelas & seluruh tugas aktif pada kelas ini
            taskNotificationHelper.cancelKelasReminder(kelas.id)
            val activeTugas = produktifDao.getActiveTugasByKelasSync(kelas.id)
            activeTugas.forEach { taskNotificationHelper.cancelTaskReminders(it.id) }

            // 2. Hapus tugas aktif & catatan milik kelas (tugas yang sudah selesai tetap disimpan untuk Riwayat)
            produktifDao.deleteActiveTugasByKelas(kelas.id)
            produktifDao.deleteCatatanByKelas(kelas.id)

            // 3. Hapus data kelas
            produktifDao.deleteKelas(kelas)
            _isDeleted.value = true
        }
    }
}