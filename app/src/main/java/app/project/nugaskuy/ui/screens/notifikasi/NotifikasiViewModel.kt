package app.project.nugaskuy.ui.screens.notifikasi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.NotifikasiEntity
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotifikasiUiState(
    val allNotifikasi: List<NotifikasiEntity> = emptyList(),
    val existingKelasIds: Set<Int> = emptySet(),
    val unreadCount: Int = 0,
    val selectedIds: Set<Int> = emptySet(),
    val isSelectionMode: Boolean = false,
    val isDarkMode: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NotifikasiViewModel @Inject constructor(
    private val produktifDao: ProduktifDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _selectedIds = MutableStateFlow<Set<Int>>(emptySet())
    private val _isSelectionMode = MutableStateFlow(false)
    private var currentUserId: Int? = null

    val uiState: StateFlow<NotifikasiUiState> = combine(
        sessionManager.loggedInUserId,
        sessionManager.isDarkMode,
        _selectedIds,
        _isSelectionMode
    ) { userId, isDark, selected, selectionMode ->
        Quad(userId, isDark, selected, selectionMode)
    }.flatMapLatest { (userId, isDark, selected, selectionMode) ->
        if (userId == null) {
            flowOf(NotifikasiUiState(isDarkMode = isDark))
        } else {
            currentUserId = userId
            combine(
                produktifDao.getNotifikasiByUser(userId),
                produktifDao.getKelasByUser(userId)
            ) { list, kelasList ->
                val validSelected = selected.filter { id -> list.any { it.id == id } }.toSet()
                val activeKelasIds = kelasList.map { it.id }.toSet()
                NotifikasiUiState(
                    allNotifikasi = list,
                    existingKelasIds = activeKelasIds,
                    unreadCount = list.count { !it.isRead },
                    selectedIds = validSelected,
                    isSelectionMode = selectionMode,
                    isDarkMode = isDark
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotifikasiUiState())

    fun markAsRead(notifId: Int) {
        viewModelScope.launch {
            produktifDao.markNotifikasiAsRead(notifId)
        }
    }

    fun markAllAsRead() {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            produktifDao.markAllNotifikasiAsRead(uid)
            exitSelectionMode()
        }
    }

    fun toggleSelectionMode() {
        val next = !_isSelectionMode.value
        _isSelectionMode.value = next
        if (!next) _selectedIds.value = emptySet()
    }

    fun enterSelectionWithItem(notifId: Int) {
        _isSelectionMode.value = true
        _selectedIds.update { it + notifId }
    }

    fun toggleSelectItem(notifId: Int) {
        _selectedIds.update { current ->
            if (current.contains(notifId)) current - notifId else current + notifId
        }
    }

    fun selectAllItems() {
        val allIds = uiState.value.allNotifikasi.map { it.id }.toSet()
        _selectedIds.value = allIds
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun markSelectedAsRead() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            produktifDao.markSelectedNotifikasiAsRead(ids)
            exitSelectionMode()
        }
    }

    fun deleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            produktifDao.deleteSelectedNotifikasi(ids)
            exitSelectionMode()
        }
    }

    fun deleteAllNotifikasi() {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            produktifDao.deleteAllNotifikasi(uid)
            exitSelectionMode()
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)