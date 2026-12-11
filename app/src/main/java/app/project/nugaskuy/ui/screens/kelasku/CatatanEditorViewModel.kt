package app.project.nugaskuy.ui.screens.kelasku

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CatatanEditorUiState(
    val existingCatatan: CatatanEntity? = null,
    val availableKelas: List<KelasEntity> = emptyList(),
    val initialKelasId: Int = 0, // 0 = Catatan Umum, >0 = ID Mata Kuliah
    val isLoaded: Boolean = false,
    val isSavedOrDeleted: Boolean = false
)

@HiltViewModel
class CatatanEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionManager: SessionManager,
    private val produktifDao: ProduktifDao
) : ViewModel() {

    val kelasId: Int = savedStateHandle.get<Int>("kelasId") ?: 0
    val catatanId: Int = savedStateHandle.get<Int>("catatanId") ?: -1

    private val _uiState = MutableStateFlow(CatatanEditorUiState(initialKelasId = kelasId))
    val uiState: StateFlow<CatatanEditorUiState> = _uiState.asStateFlow()

    private var activeUserId: Int? = null

    init {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first()
            activeUserId = userId
            val kelasList = if (userId != null) produktifDao.getKelasByUser(userId).first() else emptyList()

            val found = if (catatanId > 0) produktifDao.getCatatanById(catatanId) else null
            // Jika mode edit -> pakai kelasId asli (termasuk 0 untuk Catatan Umum)
            // Jika baru -> pakai kelasId dari navigasi (0 = Catatan Umum, >0 = kelas spesifik)
            val resolvedKelasId = found?.kelasId ?: kelasId.coerceAtLeast(0)

            _uiState.update {
                it.copy(
                    existingCatatan = found,
                    availableKelas = kelasList,
                    initialKelasId = resolvedKelasId,
                    isLoaded = true
                )
            }
        }
    }

    fun reloadCatatan() {
        viewModelScope.launch {
            if (catatanId > 0) {
                val found = produktifDao.getCatatanById(catatanId)
                _uiState.update { it.copy(existingCatatan = found, isLoaded = true) }
            }
        }
    }

    fun simpanCatatan(
        targetKelasId: Int,
        judul: String,
        plainText: String,
        htmlContent: String,
        imagePaths: List<String>,
        fileAttachments: List<Pair<String, String>>
    ) {
        val uid = activeUserId ?: _uiState.value.existingCatatan?.userId ?: return
        // targetKelasId == 0 diperbolehkan (Catatan Umum)
        if (judul.isBlank() || targetKelasId < 0) return

        val joinedImages = imagePaths.filter { it.isNotBlank() }.joinToString("|")
        val joinedFiles = fileAttachments
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }
            .joinToString("|") { "${it.first}::${it.second}" }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = _uiState.value.existingCatatan
            if (existing == null) {
                produktifDao.insertCatatan(
                    CatatanEntity(
                        userId = uid,
                        kelasId = targetKelasId,
                        judulCatatan = judul.trim(),
                        isiCatatan = plainText.trim(),
                        isiHtml = htmlContent,
                        imageUris = joinedImages,
                        fileAttachments = joinedFiles,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                produktifDao.updateCatatan(
                    existing.copy(
                        kelasId = targetKelasId,
                        judulCatatan = judul.trim(),
                        isiCatatan = plainText.trim(),
                        isiHtml = htmlContent,
                        imageUris = joinedImages,
                        fileAttachments = joinedFiles,
                        updatedAt = now
                    )
                )
            }
            _uiState.update { it.copy(isSavedOrDeleted = true) }
        }
    }

    fun hapusCatatan() {
        val existing = _uiState.value.existingCatatan ?: return
        viewModelScope.launch {
            produktifDao.deleteCatatan(existing)
            _uiState.update { it.copy(isSavedOrDeleted = true) }
        }
    }
}