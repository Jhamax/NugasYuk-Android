package app.project.nugaskuy.ui.screens.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.dao.UserDao
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.notification.TaskNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KelasWithProgress(
    val kelas: KelasEntity,
    val progressPercent: Int
)

data class DeadlineTugasUiModel(
    val tugas: TugasEntity,
    val namaKelas: String
)

data class BerandaUiState(
    val namaUser: String = "Mahasiswa",
    val fotoUri: String? = null,
    val isDarkMode: Boolean = false,
    val unreadNotifCount: Int = 0,
    val streakHari: Int = 0,
    val tugasSelesaiCount: Int = 0,
    val totalTugasCount: Int = 0,
    val daftarKelas: List<KelasWithProgress> = emptyList(),
    val deadlineMendesak: List<DeadlineTugasUiModel> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BerandaViewModel @Inject constructor(
    private val userDao: UserDao,
    private val produktifDao: ProduktifDao,
    private val taskNotificationHelper: TaskNotificationHelper,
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
                    produktifDao.getUnreadNotifikasiCount(userId),
                    sessionManager.isDarkMode
                ) { user, kelasList, tugasList, unreadCount, isDark ->
                    if (user == null) {
                        viewModelScope.launch { sessionManager.clearSession() }
                    }

                    val namaDepan = user?.namaLengkap
                        ?.trim()
                        ?.split("\\s+".toRegex())
                        ?.firstOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: "Mahasiswa"

                    val kelasMap = kelasList.associateBy { it.id }

                    // Hanya hitung tugas yang selesai ATAU tugas aktif yang kelasnya masih tersedia
                    val validTugasList = tugasList.filter { it.isSelesai || kelasMap.containsKey(it.kelasId) }
                    val selesai = validTugasList.count { it.isSelesai }
                    val total = validTugasList.size

                    val kelasProgress = kelasList.map { kelas ->
                        val tugasKelas = tugasList.filter { it.kelasId == kelas.id }
                        val persen = if (tugasKelas.isEmpty()) 0 else {
                            (tugasKelas.count { it.isSelesai } * 100) / tugasKelas.size
                        }
                        KelasWithProgress(kelas, persen)
                    }

                    // Hanya tampilkan deadline mendesak dari kelas yang masih aktif/ada
                    val mendesak = tugasList
                        .filter { !it.isSelesai && kelasMap.containsKey(it.kelasId) }
                        .take(5)
                        .map { tugas ->
                            DeadlineTugasUiModel(
                                tugas = tugas,
                                namaKelas = kelasMap[tugas.kelasId]!!.namaKelas
                            )
                        }

                    BerandaUiState(
                        namaUser = namaDepan,
                        fotoUri = user?.fotoUri,
                        isDarkMode = isDark,
                        unreadNotifCount = unreadCount,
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
            val completedAt = if (next) System.currentTimeMillis() else null
            produktifDao.updateStatusTugas(
                tugasId = tugas.id,
                isSelesai = next,
                completedAt = completedAt
            )
            val namaKelas = uiState.value.daftarKelas.find { it.kelas.id == tugas.kelasId }?.kelas?.namaKelas ?: "Mata Kuliah"
            if (next && completedAt != null) {
                taskNotificationHelper.onTaskCompleted(tugas, namaKelas, completedAt)
            } else {
                taskNotificationHelper.scheduleTaskReminders(tugas.copy(isSelesai = false), namaKelas)
            }
        }
    }
}