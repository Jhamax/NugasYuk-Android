package app.project.nugaskuy.ui.screens.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.dao.UserDao
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.notification.TaskNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

enum class TimelineTipe {
    KELAS,
    AGENDA,
    TUGAS
}

data class JadwalTimelineItem(
    val id: String,
    val tipe: TimelineTipe,
    val jamLabel: String,
    val sortMinutes: Int,
    val judul: String,
    val subjudul: String,
    val isSelesai: Boolean = false,
    val kelasId: Int? = null,
    val warnaLabel: String = "BLUE",
    val iconName: String = "CODE",
    val logoUri: String? = null
)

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
    val deadlineMendesak: List<DeadlineTugasUiModel> = emptyList(),
    val agendaList: List<AgendaEntity> = emptyList(),
    val jadwalHariIni: List<JadwalTimelineItem> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BerandaViewModel @Inject constructor(
    private val userDao: UserDao,
    private val produktifDao: ProduktifDao,
    private val taskNotificationHelper: TaskNotificationHelper,
    private val sessionManager: SessionManager
) : ViewModel() {

    private var currentUserId: Int? = null

    val uiState: StateFlow<BerandaUiState> = sessionManager.loggedInUserId
        .flatMapLatest { userId ->
            currentUserId = userId
            if (userId == null) {
                flowOf(BerandaUiState())
            } else {
                val baseFlow = combine(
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

                combine(baseFlow, produktifDao.getAgendaByUser(userId)) { state, agenda ->
                    val todayCal = Calendar.getInstance()
                    val todayYear = todayCal.get(Calendar.YEAR)
                    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)
                    val todayDayOfWeek = todayCal.get(Calendar.DAY_OF_WEEK) // 1=Minggu, 2=Senin..7=Sabtu (untuk Agenda Rutinan)
                    val todayKelasHari = (todayDayOfWeek + 5) % 7 + 1      // 1=Senin, 2=Selasa..7=Minggu (untuk KelasEntity)
                    val jamFmt = SimpleDateFormat("HH.mm", Locale("id", "ID"))

                    val timeline = mutableListOf<JadwalTimelineItem>()

                    // 1. Dari KELASKU (jadwal kuliah hari ini)
                    state.daftarKelas
                        .map { it.kelas }
                        .filter { it.isAktif && it.jadwalHari == todayKelasHari }
                        .forEach { kelas ->
                            val jamMulai = kelas.jadwalJamMulai?.replace(":", ".") ?: "00.00"
                            val sortMin = parseMinutes(jamMulai)
                            val sub = buildString {
                                append(jamMulai)
                                if (!kelas.jadwalJamSelesai.isNullOrBlank()) {
                                    append("–${kelas.jadwalJamSelesai.replace(":", ".")}")
                                }
                                if (!kelas.ruangan.isNullOrBlank()) {
                                    append(" • ${kelas.ruangan}")
                                } else {
                                    append(" • ${kelas.namaDosen}")
                                }
                            }
                            timeline.add(
                                JadwalTimelineItem(
                                    id = "kelas_${kelas.id}",
                                    tipe = TimelineTipe.KELAS,
                                    jamLabel = jamMulai,
                                    sortMinutes = sortMin,
                                    judul = kelas.namaKelas,
                                    subjudul = sub,
                                    kelasId = kelas.id,
                                    iconName = kelas.iconName,
                                    logoUri = kelas.logoUri,
                                    warnaLabel = kelas.warnaLabel
                                )
                            )
                        }

                    // 2. Dari AGENDA (sekali waktu hari ini ATAU rutinan yang cocok dengan hari ini)
                    agenda.filter { item ->
                        if (item.isRutinan) {
                            val hariSet = item.hariRutinan.split(",")
                                .mapNotNull { it.trim().toIntOrNull() }
                                .toSet()
                            hariSet.contains(todayDayOfWeek)
                        } else {
                            val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
                            c.get(Calendar.YEAR) == todayYear &&
                                    c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
                        }
                    }.forEach { item ->
                        val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
                        val sortMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                        val jamLbl = jamFmt.format(c.time)
                        val prefix = if (item.isRutinan) "Rutinan • " else ""
                        val kategoriLabel = if (item.kategori.equals("PRIBADI", true)) "(Pribadi)" else item.kategori
                        val sub = if (item.catatan.isNotBlank()) {
                            "$prefix$kategoriLabel • ${item.catatan}"
                        } else {
                            "${prefix}Agenda $kategoriLabel"
                        }
                        timeline.add(
                            JadwalTimelineItem(
                                id = "agenda_${item.id}",
                                tipe = TimelineTipe.AGENDA,
                                jamLabel = jamLbl,
                                sortMinutes = sortMin,
                                judul = item.judul,
                                subjudul = sub,
                                isSelesai = item.isSelesai
                            )
                        )
                    }

                    // 3. Dari TUGAS DEADLINE hari ini
                    state.deadlineMendesak.filter { dm ->
                        val c = Calendar.getInstance().apply { timeInMillis = dm.tugas.deadlineTimestamp }
                        c.get(Calendar.YEAR) == todayYear &&
                                c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
                    }.forEach { dm ->
                        val c = Calendar.getInstance().apply { timeInMillis = dm.tugas.deadlineTimestamp }
                        val sortMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                        val jamLbl = jamFmt.format(c.time)
                        timeline.add(
                            JadwalTimelineItem(
                                id = "tugas_${dm.tugas.id}",
                                tipe = TimelineTipe.TUGAS,
                                jamLabel = jamLbl,
                                sortMinutes = sortMin,
                                judul = dm.tugas.judulTugas,
                                subjudul = "Deadline • ${dm.namaKelas}",
                                isSelesai = dm.tugas.isSelesai,
                                kelasId = dm.tugas.kelasId
                            )
                        )
                    }

                    state.copy(
                        agendaList = agenda,
                        jadwalHariIni = timeline.sortedBy { it.sortMinutes }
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

    fun tambahAgenda(
        judul: String,
        kategori: String,
        tanggalTimestamp: Long,
        catatan: String,
        isRutinan: Boolean,
        hariRutinan: String
    ) {
        val userId = currentUserId ?: return
        if (judul.isBlank()) return
        viewModelScope.launch {
            val newAgenda = AgendaEntity(
                userId = userId,
                judul = judul.trim(),
                kategori = kategori,
                tanggalTimestamp = tanggalTimestamp,
                catatan = catatan.trim(),
                isRutinan = isRutinan,
                hariRutinan = if (isRutinan) hariRutinan else ""
            )
            val generatedId = produktifDao.insertAgenda(newAgenda).toInt()
            taskNotificationHelper.scheduleAgendaReminder(newAgenda.copy(id = generatedId))
        }
    }

    fun editAgenda(
        existing: AgendaEntity,
        judul: String,
        kategori: String,
        tanggalTimestamp: Long,
        catatan: String,
        isRutinan: Boolean,
        hariRutinan: String
    ) {
        if (judul.isBlank()) return
        viewModelScope.launch {
            val updated = existing.copy(
                judul = judul.trim(),
                kategori = kategori,
                tanggalTimestamp = tanggalTimestamp,
                catatan = catatan.trim(),
                isRutinan = isRutinan,
                hariRutinan = if (isRutinan) hariRutinan else ""
            )
            produktifDao.updateAgenda(updated)
            taskNotificationHelper.scheduleAgendaReminder(updated)
        }
    }

    fun toggleAgendaSelesai(agenda: AgendaEntity) {
        viewModelScope.launch {
            val next = !agenda.isSelesai
            produktifDao.updateStatusAgenda(agenda.id, next)
            if (next) {
                taskNotificationHelper.cancelAgendaReminder(agenda.id)
            } else {
                taskNotificationHelper.scheduleAgendaReminder(agenda.copy(isSelesai = false))
            }
        }
    }

    fun hapusAgenda(agenda: AgendaEntity) {
        viewModelScope.launch {
            taskNotificationHelper.cancelAgendaReminder(agenda.id)
            produktifDao.deleteAgenda(agenda)
        }
    }

    private fun parseMinutes(jamText: String): Int {
        val parts = jamText.replace(":", ".").split(".")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (hour * 60) + min
    }
}