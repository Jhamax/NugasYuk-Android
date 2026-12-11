package app.project.nugaskuy.ui.screens.riwayat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.FocusSessionEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class DailyStatPoint(
    val dayLabel: String,
    val tasksCompletedCount: Int,
    val focusMinutes: Int,
    val isToday: Boolean
)

data class CompletedTugasItem(
    val tugas: TugasEntity,
    val namaKelas: String,
    val isKelasDeleted: Boolean,
    val warnaLabel: String,
    val completedAtMillis: Long,
    val isTepatWaktu: Boolean
)

data class FocusSessionItem(
    val session: FocusSessionEntity,
    val displayNamaKelas: String,
    val isKelasDeleted: Boolean
)

data class RiwayatUiState(
    val streakDays: Int = 0,
    val summaryLabel: String = "Tugas Hari Ini",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val progressFraction: Float = 0f,
    val motivationalMessage: String = "Yuk mulai selesaikan tugas pertamamu!",
    val totalTugasSelesaiAllTime: Int = 0,
    val totalTepatWaktu: Int = 0,
    val totalTerlambat: Int = 0,
    val totalFocusMinutesAllTime: Int = 0,
    val weeklyStats: List<DailyStatPoint> = emptyList(),
    val riwayatTugasList: List<CompletedTugasItem> = emptyList(),
    val riwayatFokusList: List<FocusSessionItem> = emptyList(),
    val isDarkMode: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RiwayatViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val produktifDao: ProduktifDao
) : ViewModel() {

    private val currentUserId = sessionManager.loggedInUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiState: StateFlow<RiwayatUiState> = combine(
        sessionManager.loggedInUserId,
        sessionManager.isDarkMode
    ) { userId, isDark ->
        userId to isDark
    }.flatMapLatest { (userId, isDark) ->
        if (userId == null) {
            flowOf(RiwayatUiState(isDarkMode = isDark))
        } else {
            combine(
                produktifDao.getKelasByUser(userId),
                produktifDao.getTugasByUser(userId),
                produktifDao.getFocusSessionsByUser(userId)
            ) { kelasList, tugasList, focusSessions ->
                buildRiwayatState(
                    kelasList = kelasList,
                    tugasList = tugasList,
                    focusSessions = focusSessions,
                    isDarkMode = isDark
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RiwayatUiState()
    )

    private fun buildRiwayatState(
        kelasList: List<KelasEntity>,
        tugasList: List<TugasEntity>,
        focusSessions: List<FocusSessionEntity>,
        isDarkMode: Boolean
    ): RiwayatUiState {
        val kelasMap = kelasList.associateBy { it.id }
        val dayKeyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDayFormatter = SimpleDateFormat("EEE", Locale("id", "ID"))

        val todayStart = getStartOfDayMillis(System.currentTimeMillis())
        val tomorrowStart = todayStart + 86_400_000L

        // Hanya masukkan tugas aktif yang kelasnya masih ada, atau tugas yang sudah selesai
        val validTugasList = tugasList.filter { it.isSelesai || kelasMap.containsKey(it.kelasId) }

        val tugasHariIni = validTugasList.filter { tugas ->
            val dueToday = tugas.deadlineTimestamp in todayStart until tomorrowStart
            val doneToday = tugas.isSelesai && (tugas.completedTimestamp ?: 0L) in todayStart until tomorrowStart
            dueToday || doneToday
        }

        val (summaryLabel, completedCount, totalCount) = if (tugasHariIni.isNotEmpty()) {
            Triple("Tugas Hari Ini", tugasHariIni.count { it.isSelesai }, tugasHariIni.size)
        } else {
            Triple("Total Tugas", validTugasList.count { it.isSelesai }, validTugasList.size)
        }

        val progress = if (totalCount > 0) {
            (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val motivation = when {
            totalCount == 0 -> "Belum ada tugas terdaftar. Tambahkan tugas di Kelasku!"
            completedCount == totalCount -> "Luar biasa! Semua tugas berhasil dituntaskan!"
            progress >= 0.7f -> "Sedikit lagi, kamu pasti bisa!"
            progress >= 0.4f -> "Progres bagus! Terus pertahankan ritme belajarmu."
            else -> "Ayo mulai satu langkah kecil hari ini!"
        }

        val completedTugasItems = tugasList
            .filter { it.isSelesai }
            .map { tugas ->
                val doneAt = tugas.completedTimestamp ?: tugas.deadlineTimestamp
                val kelas = kelasMap[tugas.kelasId]
                val isDeleted = kelas == null
                val isOnTime = doneAt <= tugas.deadlineTimestamp
                CompletedTugasItem(
                    tugas = tugas,
                    namaKelas = kelas?.namaKelas ?: "Mata kuliah telah dihapus",
                    isKelasDeleted = isDeleted,
                    warnaLabel = kelas?.warnaLabel ?: "BLUE",
                    completedAtMillis = doneAt,
                    isTepatWaktu = isOnTime
                )
            }
            .sortedByDescending { it.completedAtMillis }

        val focusSessionItems = focusSessions.map { session ->
            val kId = session.kelasId
            val kelas = if (kId != null) kelasMap[kId] else null
            val isDeleted = kId != null && kelas == null
            val labelKelas = when {
                kId == null -> session.namaKelas ?: "Belajar Umum"
                kelas != null -> kelas.namaKelas
                else -> "${session.namaKelas ?: "Mata Kuliah"} (Telah dihapus)"
            }
            FocusSessionItem(
                session = session,
                displayNamaKelas = labelKelas,
                isKelasDeleted = isDeleted
            )
        }

        val tepatWaktuCount = completedTugasItems.count { it.isTepatWaktu }
        val terlambatCount = completedTugasItems.size - tepatWaktuCount

        val activeDayKeys = mutableSetOf<String>()
        completedTugasItems.forEach { item ->
            activeDayKeys.add(dayKeyFormatter.format(Date(item.completedAtMillis)))
        }
        focusSessions.forEach { session ->
            activeDayKeys.add(dayKeyFormatter.format(Date(session.completedAt)))
        }

        var streak = 0
        val calCursor = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = dayKeyFormatter.format(calCursor.time)
        if (!activeDayKeys.contains(todayKey)) {
            calCursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (activeDayKeys.contains(dayKeyFormatter.format(calCursor.time))) {
            streak++
            calCursor.add(Calendar.DAY_OF_YEAR, -1)
        }

        val weeklyPoints = mutableListOf<DailyStatPoint>()
        for (daysAgo in 6 downTo 0) {
            val dayStart = todayStart - (daysAgo * 86_400_000L)
            val dayEnd = dayStart + 86_400_000L

            val tasksOnDay = completedTugasItems.count { it.completedAtMillis in dayStart until dayEnd }
            val focusMinsOnDay = focusSessions
                .filter { it.completedAt in dayStart until dayEnd }
                .sumOf { it.durasiMenit }

            val rawLabel = shortDayFormatter.format(Date(dayStart)).replace(".", "")
            val cleanLabel = rawLabel.take(3).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString()
            }

            weeklyPoints.add(
                DailyStatPoint(
                    dayLabel = cleanLabel,
                    tasksCompletedCount = tasksOnDay,
                    focusMinutes = focusMinsOnDay,
                    isToday = daysAgo == 0
                )
            )
        }

        val totalFocusMinutes = focusSessions.sumOf { it.durasiMenit }

        return RiwayatUiState(
            streakDays = streak,
            summaryLabel = summaryLabel,
            completedCount = completedCount,
            totalCount = totalCount,
            progressFraction = progress,
            motivationalMessage = motivation,
            totalTugasSelesaiAllTime = completedTugasItems.size,
            totalTepatWaktu = tepatWaktuCount,
            totalTerlambat = terlambatCount,
            totalFocusMinutesAllTime = totalFocusMinutes,
            weeklyStats = weeklyPoints,
            riwayatTugasList = completedTugasItems,
            riwayatFokusList = focusSessionItems,
            isDarkMode = isDarkMode
        )
    }

    fun deleteSingleTugasHistory(tugas: TugasEntity) {
        viewModelScope.launch {
            produktifDao.deleteTugas(tugas)
        }
    }

    fun deleteAllTugasHistory() {
        val uid = currentUserId.value ?: return
        viewModelScope.launch {
            produktifDao.deleteAllCompletedTugas(uid)
        }
    }

    fun deleteSingleFocusHistory(session: FocusSessionEntity) {
        viewModelScope.launch {
            produktifDao.deleteFocusSession(session)
        }
    }

    fun deleteAllFocusHistory() {
        val uid = currentUserId.value ?: return
        viewModelScope.launch {
            produktifDao.deleteAllFocusSessions(uid)
        }
    }

    private fun getStartOfDayMillis(timeMillis: Long): Long {
        return Calendar.getInstance().apply {
            this.timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}