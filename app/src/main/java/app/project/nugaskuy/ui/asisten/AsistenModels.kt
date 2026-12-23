package app.project.nugaskuy.ui.asisten

import java.util.UUID

sealed class AsistenAction {
    data class BukaCatatan(val catatanId: Int, val kelasId: Int) : AsistenAction()
    data class BukaKelas(val kelasId: Int) : AsistenAction()
    data class BukaTugas(val tugasId: Int, val kelasId: Int) : AsistenAction()
    data class TambahCatatan(val kelasId: Int? = null) : AsistenAction()
    data class TambahTugas(val kelasId: Int? = null) : AsistenAction()
    data object MulaiFokus : AsistenAction()
    data object BukaNotifikasi : AsistenAction()
    data object TandaiSemuaNotifDibaca : AsistenAction()
    data object TambahKelas : AsistenAction()
}

data class AsistenCardItem(
    val title: String,
    val subtitle: String,
    val badge: String? = null,
    val action: AsistenAction
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val cards: List<AsistenCardItem> = emptyList(),
    val quickActions: List<Pair<String, AsistenAction>> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)