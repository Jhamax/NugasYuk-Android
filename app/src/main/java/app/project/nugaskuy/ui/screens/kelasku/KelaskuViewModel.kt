package app.project.nugaskuy.ui.screens.kelasku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.notification.TaskNotificationHelper
import app.project.nugaskuy.ui.components.SEMESTER_OPTIONS
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KelasCardModel(
    val kelas: KelasEntity,
    val totalTugas: Int,
    val tugasSelesai: Int,
    val progressPercent: Int
)

data class KelaskuUiState(
    val isDarkMode: Boolean = false,
    val searchQuery: String = "",
    val selectedStatus: String = "Aktif", // "Aktif", "Selesai", "Semua"
    val selectedSemester: String = "Semua",
    val selectedColorFilter: String? = null, // null = All Colors
    val availableSemesters: List<String> = listOf("Semua") + SEMESTER_OPTIONS,
    val filteredKelas: List<KelasCardModel> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class KelaskuViewModel @Inject constructor(
    private val produktifDao: ProduktifDao,
    private val taskNotificationHelper: TaskNotificationHelper,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedStatus = MutableStateFlow("Aktif")
    private val _selectedSemester = MutableStateFlow("Semua")
    private val _selectedColor = MutableStateFlow<String?>(null)

    private val currentUserId = sessionManager.loggedInUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiState: StateFlow<KelaskuUiState> = currentUserId
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(KelaskuUiState())
            } else {
                combine(
                    produktifDao.getKelasByUser(userId),
                    produktifDao.getTugasByUser(userId),
                    sessionManager.isDarkMode,
                    _searchQuery,
                    _selectedStatus,
                    _selectedSemester,
                    _selectedColor
                ) { args ->
                    @Suppress("UNCHECKED_CAST")
                    val kelasList = args[0] as List<KelasEntity>
                    @Suppress("UNCHECKED_CAST")
                    val tugasList = args[1] as List<TugasEntity>
                    val isDark = args[2] as Boolean
                    val query = args[3] as String
                    val status = args[4] as String
                    val semester = args[5] as String
                    val color = args[6] as String?

                    val mapped = kelasList
                        .filter { kelas ->
                            val matchQuery = query.isBlank() ||
                                    kelas.namaKelas.contains(query, ignoreCase = true) ||
                                    kelas.namaDosen.contains(query, ignoreCase = true)
                            val matchStatus = when (status) {
                                "Aktif" -> kelas.isAktif
                                "Selesai" -> !kelas.isAktif
                                else -> true
                            }
                            val matchSemester = semester == "Semua" || kelas.semester == semester
                            val matchColor = color == null || kelas.warnaLabel == color
                            matchQuery && matchStatus && matchSemester && matchColor
                        }
                        .map { kelas ->
                            val tugasKelas = tugasList.filter { it.kelasId == kelas.id }
                            val selesai = tugasKelas.count { it.isSelesai }
                            val total = tugasKelas.size
                            val persen = if (total == 0) 0 else (selesai * 100) / total
                            KelasCardModel(kelas, total, selesai, persen)
                        }

                    KelaskuUiState(
                        isDarkMode = isDark,
                        searchQuery = query,
                        selectedStatus = status,
                        selectedSemester = semester,
                        selectedColorFilter = color,
                        availableSemesters = listOf("Semua") + SEMESTER_OPTIONS,
                        filteredKelas = mapped
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KelaskuUiState())

    fun onSearchChange(q: String) { _searchQuery.value = q }
    fun onStatusChange(s: String) { _selectedStatus.value = s }
    fun onSemesterChange(sem: String) { _selectedSemester.value = sem }
    fun selectAllColors() { _selectedColor.value = null }
    fun onColorToggle(colorKey: String) {
        _selectedColor.value = if (_selectedColor.value == colorKey) null else colorKey
    }

    fun tambahKelas(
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
        val uid = currentUserId.value ?: return
        if (namaKelas.isBlank() || namaDosen.isBlank()) return
        viewModelScope.launch {
            val newKelas = KelasEntity(
                userId = uid,
                namaKelas = namaKelas.trim(),
                namaDosen = namaDosen.trim(),
                semester = semester.trim(),
                iconName = iconName,
                logoUri = logoUri,
                warnaLabel = warnaLabel,
                isAktif = true,
                jadwalHari = jadwalHari,
                jadwalJamMulai = jadwalJamMulai?.takeIf { it.isNotBlank() },
                jadwalJamSelesai = jadwalJamSelesai?.takeIf { it.isNotBlank() },
                ruangan = ruangan?.trim()?.takeIf { it.isNotBlank() },
                reminderKelasAktif = reminderKelasAktif && jadwalHari != null && !jadwalJamMulai.isNullOrBlank()
            )
            val generatedId = produktifDao.insertKelas(newKelas).toInt()
            if (newKelas.reminderKelasAktif) {
                taskNotificationHelper.scheduleKelasReminder(newKelas.copy(id = generatedId))
            }
        }
    }
}