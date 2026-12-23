package app.project.nugaskuy.ui.screens.fokus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.FocusSessionEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class PomodoroMode {
    FOKUS,
    ISTIRAHAT
}

enum class CatatanFilterType(val label: String) {
    SEMUA("Semua"),
    UMUM("Catatan Umum"),
    KELAS("Catatan Kelas"),
    BERLAMPIRAN("Ada Lampirban")
}

enum class CatatanSortOrder(val label: String) {
    TERBARU("Terbaru"),
    TERLAMA("Terlama"),
    JUDUL_AZ("Judul A-Z")
}

data class FokusUiState(
    val mode: PomodoroMode = PomodoroMode.FOKUS,
    val focusDurationMinutes: Int = 25,
    val breakDurationMinutes: Int = 5,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isSessionJustFinished: Boolean = false,
    val currentCycle: Int = 1,
    val maxCycles: Int = 4,
    val isVoiceReminderEnabled: Boolean = true,
    val todayFocusMinutes: Int = 0,
    val kelasList: List<KelasEntity> = emptyList(),
    val selectedKelas: KelasEntity? = null,
    val catatanList: List<CatatanEntity> = emptyList(),
    val filteredCatatanList: List<CatatanEntity> = emptyList(),
    val totalCatatanCount: Int = 0,
    val searchQuery: String = "",
    val filterType: CatatanFilterType = CatatanFilterType.SEMUA,
    val selectedFilterKelasId: Int? = null,
    val sortOrder: CatatanSortOrder = CatatanSortOrder.TERBARU,
    val showAllCatatan: Boolean = false,
    val isDarkMode: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FokusViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val produktifDao: ProduktifDao,
    private val feedbackManager: PomodoroFeedbackManager
) : ViewModel() {

    private val _timerState = MutableStateFlow(FokusUiState())
    private var timerJob: Job? = null
    private var currentUserId: Int? = null

    val uiState: StateFlow<FokusUiState> = combine(
        _timerState,
        sessionManager.loggedInUserId,
        sessionManager.isDarkMode
    ) { timer, userId, isDark ->
        Triple(timer, userId, isDark)
    }.flatMapLatest { (timer, userId, isDark) ->
        if (userId == null) {
            flowOf(timer.copy(isDarkMode = isDark))
        } else {
            currentUserId = userId
            combine(
                produktifDao.getKelasByUser(userId),
                produktifDao.getCatatanByUser(userId),
                produktifDao.getFocusSessionsByUser(userId)
            ) { kelasList, catatanList, sessions ->
                val startOfDay = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val todayMinutes = sessions
                    .filter { it.completedAt >= startOfDay }
                    .sumOf { it.durasiMenit }

                val validSelectedKelas = timer.selectedKelas?.let { sel ->
                    kelasList.find { it.id == sel.id }
                }

                val validFilterKelasId = timer.selectedFilterKelasId?.takeIf { fId ->
                    kelasList.any { it.id == fId }
                }

                val kelasNameMap = kelasList.associate { it.id to it.namaKelas }
                val filteredNotes = applyCatatanFilterAndSort(
                    catatanList = catatanList,
                    kelasNameMap = kelasNameMap,
                    searchQuery = timer.searchQuery,
                    filterType = timer.filterType,
                    selectedFilterKelasId = validFilterKelasId,
                    sortOrder = timer.sortOrder
                )

                timer.copy(
                    kelasList = kelasList,
                    selectedKelas = validSelectedKelas,
                    selectedFilterKelasId = validFilterKelasId,
                    catatanList = catatanList,
                    filteredCatatanList = filteredNotes,
                    totalCatatanCount = catatanList.size,
                    todayFocusMinutes = todayMinutes,
                    isDarkMode = isDark
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FokusUiState()
    )

    private fun applyCatatanFilterAndSort(
        catatanList: List<CatatanEntity>,
        kelasNameMap: Map<Int, String>,
        searchQuery: String,
        filterType: CatatanFilterType,
        selectedFilterKelasId: Int?,
        sortOrder: CatatanSortOrder
    ): List<CatatanEntity> {
        val query = searchQuery.trim()

        val filtered = catatanList.filter { catatan ->
            // 1. Filter Kategori
            val matchesFilter = when (filterType) {
                CatatanFilterType.SEMUA -> true
                CatatanFilterType.UMUM -> catatan.kelasId == 0
                CatatanFilterType.KELAS -> {
                    if (selectedFilterKelasId != null) {
                        catatan.kelasId == selectedFilterKelasId
                    } else {
                        catatan.kelasId > 0
                    }
                }
                CatatanFilterType.BERLAMPIRAN -> {
                    catatan.imageUris.isNotBlank() || catatan.fileAttachments.isNotBlank()
                }
            }

            if (!matchesFilter) return@filter false

            // 2. Filter Pencarian (Judul, Isi, Nama Kelas, atau kata "umum")
            if (query.isBlank()) return@filter true

            val kategoriLabel = if (catatan.kelasId == 0) {
                "Catatan Umum Belajar Mandiri"
            } else {
                kelasNameMap[catatan.kelasId].orEmpty()
            }

            catatan.judulCatatan.contains(query, ignoreCase = true) ||
                    catatan.isiCatatan.contains(query, ignoreCase = true) ||
                    kategoriLabel.contains(query, ignoreCase = true)
        }

        // 3. Urutkan
        return when (sortOrder) {
            CatatanSortOrder.TERBARU -> filtered.sortedByDescending { it.updatedAt }
            CatatanSortOrder.TERLAMA -> filtered.sortedBy { it.updatedAt }
            CatatanSortOrder.JUDUL_AZ -> filtered.sortedBy { it.judulCatatan.lowercase() }
        }
    }

    // --- KONTROL PENCARIAN & FILTER CATATAN ---

    fun onSearchQueryChange(query: String) {
        _timerState.update { it.copy(searchQuery = query) }
    }

    fun setFilterType(type: CatatanFilterType) {
        _timerState.update { state ->
            state.copy(
                filterType = type,
                selectedFilterKelasId = if (type == CatatanFilterType.KELAS) state.selectedFilterKelasId else null
            )
        }
    }

    fun setFilterKelasId(kelasId: Int?) {
        _timerState.update {
            it.copy(
                filterType = CatatanFilterType.KELAS,
                selectedFilterKelasId = kelasId
            )
        }
    }

    fun setSortOrder(order: CatatanSortOrder) {
        _timerState.update { it.copy(sortOrder = order) }
    }

    fun toggleShowAllCatatan() {
        _timerState.update { it.copy(showAllCatatan = !it.showAllCatatan) }
    }

    fun resetCatatanFilters() {
        _timerState.update {
            it.copy(
                searchQuery = "",
                filterType = CatatanFilterType.SEMUA,
                selectedFilterKelasId = null,
                sortOrder = CatatanSortOrder.TERBARU
            )
        }
    }

    // --- KONTROL POMODORO ---

    fun selectKelasTarget(kelas: KelasEntity?) {
        _timerState.update { it.copy(selectedKelas = kelas) }
    }

    fun setPomodoroSettings(
        totalSessions: Int,
        focusMins: Int,
        breakMins: Int,
        voiceReminderEnabled: Boolean
    ) {
        timerJob?.cancel()
        feedbackManager.cancelCountdownNotification()
        _timerState.update { state ->
            val safeMaxCycles = totalSessions.coerceIn(1, 4)
            val safeCurrentCycle = state.currentCycle.coerceIn(1, safeMaxCycles)
            val activeTotal = if (state.mode == PomodoroMode.FOKUS) focusMins * 60 else breakMins * 60
            state.copy(
                maxCycles = safeMaxCycles,
                currentCycle = safeCurrentCycle,
                focusDurationMinutes = focusMins,
                breakDurationMinutes = breakMins,
                isVoiceReminderEnabled = voiceReminderEnabled,
                remainingSeconds = activeTotal,
                totalSeconds = activeTotal,
                isRunning = false,
                isSessionJustFinished = false
            )
        }
    }

    fun switchMode(targetMode: PomodoroMode) {
        timerJob?.cancel()
        feedbackManager.cancelCountdownNotification()
        _timerState.update { state ->
            val secs = if (targetMode == PomodoroMode.FOKUS) {
                state.focusDurationMinutes * 60
            } else {
                state.breakDurationMinutes * 60
            }
            state.copy(
                mode = targetMode,
                remainingSeconds = secs,
                totalSeconds = secs,
                isRunning = false,
                isSessionJustFinished = false
            )
        }
    }

    fun toggleStartPause() {
        val current = _timerState.value
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        var isFreshStart = false

        _timerState.update { state ->
            if (state.remainingSeconds <= 0) {
                isFreshStart = true
                if (state.mode == PomodoroMode.FOKUS && state.isSessionJustFinished) {
                    val breakSecs = state.breakDurationMinutes * 60
                    state.copy(
                        mode = PomodoroMode.ISTIRAHAT,
                        remainingSeconds = breakSecs,
                        totalSeconds = breakSecs,
                        isRunning = true,
                        isSessionJustFinished = false
                    )
                } else {
                    val nextCycle = if (state.mode == PomodoroMode.ISTIRAHAT) {
                        if (state.currentCycle >= state.maxCycles) 1 else state.currentCycle + 1
                    } else {
                        state.currentCycle
                    }
                    val focusSecs = state.focusDurationMinutes * 60
                    state.copy(
                        mode = PomodoroMode.FOKUS,
                        currentCycle = nextCycle,
                        remainingSeconds = focusSecs,
                        totalSeconds = focusSecs,
                        isRunning = true,
                        isSessionJustFinished = false
                    )
                }
            } else {
                if (state.remainingSeconds == state.totalSeconds) {
                    isFreshStart = true
                }
                state.copy(isRunning = true, isSessionJustFinished = false)
            }
        }

        val activeState = _timerState.value
        if (isFreshStart && activeState.isVoiceReminderEnabled) {
            val speechText = if (activeState.mode == PomodoroMode.FOKUS) {
                "Mode fokus dimulai"
            } else {
                "Mode istirahat dimulai"
            }
            feedbackManager.speak(speechText)
        }

        feedbackManager.updateCountdownNotification(
            mode = activeState.mode,
            remainingSeconds = activeState.remainingSeconds,
            totalSeconds = activeState.totalSeconds,
            currentCycle = activeState.currentCycle,
            maxCycles = activeState.maxCycles,
            kelasName = activeState.selectedKelas?.namaKelas
        )

        val milestoneRemainingSeconds = buildMilestoneRemainingSeconds(
            mode = activeState.mode,
            totalMinutes = activeState.totalSeconds / 60
        )

        timerJob = viewModelScope.launch {
            while (_timerState.value.isRunning && _timerState.value.remainingSeconds > 0) {
                delay(1000L)
                if (!_timerState.value.isRunning) break

                val nextSec = (_timerState.value.remainingSeconds - 1).coerceAtLeast(0)
                if (nextSec == 0) {
                    onTimerCompleted()
                    break
                } else {
                    _timerState.update { it.copy(remainingSeconds = nextSec) }
                    val updated = _timerState.value
                    feedbackManager.updateCountdownNotification(
                        mode = updated.mode,
                        remainingSeconds = updated.remainingSeconds,
                        totalSeconds = updated.totalSeconds,
                        currentCycle = updated.currentCycle,
                        maxCycles = updated.maxCycles,
                        kelasName = updated.selectedKelas?.namaKelas
                    )

                    if (nextSec in milestoneRemainingSeconds) {
                        feedbackManager.showMilestoneReminder(
                            mode = updated.mode,
                            remainingMinutes = nextSec / 60,
                            speakEnabled = updated.isVoiceReminderEnabled
                        )
                    }
                }
            }
        }
    }

    private fun buildMilestoneRemainingSeconds(mode: PomodoroMode, totalMinutes: Int): Set<Int> {
        val remainingMinuteMarks = if (mode == PomodoroMode.FOKUS) {
            when (totalMinutes) {
                15 -> listOf(5)
                25 -> listOf(10, 5)
                45 -> listOf(30, 15, 5)
                60 -> listOf(40, 20, 5)
                else -> if (totalMinutes > 10) listOf(totalMinutes / 2, 5) else emptyList()
            }
        } else {
            when (totalMinutes) {
                5 -> listOf(1)
                10 -> listOf(5, 2)
                15 -> listOf(10, 5, 2)
                else -> if (totalMinutes > 2) listOf(1) else emptyList()
            }
        }

        return remainingMinuteMarks
            .filter { it in 1 until totalMinutes }
            .map { it * 60 }
            .toSet()
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        _timerState.update { it.copy(isRunning = false) }
        feedbackManager.cancelCountdownNotification()
    }

    fun resetTimer() {
        timerJob?.cancel()
        feedbackManager.cancelCountdownNotification()
        _timerState.update { state ->
            val secs = if (state.mode == PomodoroMode.FOKUS) {
                state.focusDurationMinutes * 60
            } else {
                state.breakDurationMinutes * 60
            }
            state.copy(
                remainingSeconds = secs,
                totalSeconds = secs,
                isRunning = false,
                isSessionJustFinished = false
            )
        }
    }

    fun nextCycleOrPhase() {
        timerJob?.cancel()
        feedbackManager.cancelCountdownNotification()
        _timerState.update { state ->
            if (state.mode == PomodoroMode.FOKUS) {
                val breakSecs = state.breakDurationMinutes * 60
                state.copy(
                    mode = PomodoroMode.ISTIRAHAT,
                    remainingSeconds = breakSecs,
                    totalSeconds = breakSecs,
                    isRunning = false,
                    isSessionJustFinished = false
                )
            } else {
                val nextCycle = if (state.currentCycle >= state.maxCycles) 1 else state.currentCycle + 1
                val focusSecs = state.focusDurationMinutes * 60
                state.copy(
                    mode = PomodoroMode.FOKUS,
                    currentCycle = nextCycle,
                    remainingSeconds = focusSecs,
                    totalSeconds = focusSecs,
                    isRunning = false,
                    isSessionJustFinished = false
                )
            }
        }
    }

    private fun onTimerCompleted() {
        val snapshot = _timerState.value
        _timerState.update {
            it.copy(
                remainingSeconds = 0,
                isRunning = false,
                isSessionJustFinished = true
            )
        }

        feedbackManager.showCompletedNotification(
            completedMode = snapshot.mode,
            currentCycle = snapshot.currentCycle,
            maxCycles = snapshot.maxCycles,
            speakEnabled = snapshot.isVoiceReminderEnabled
        )

        if (snapshot.mode == PomodoroMode.FOKUS) {
            val uid = currentUserId ?: return
            viewModelScope.launch {
                produktifDao.insertFocusSession(
                    FocusSessionEntity(
                        userId = uid,
                        kelasId = snapshot.selectedKelas?.id,
                        namaKelas = snapshot.selectedKelas?.namaKelas,
                        durasiMenit = snapshot.focusDurationMinutes,
                        completedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun hapusCatatan(catatan: CatatanEntity) {
        viewModelScope.launch {
            produktifDao.deleteCatatan(catatan)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        feedbackManager.cancelCountdownNotification()
    }
}