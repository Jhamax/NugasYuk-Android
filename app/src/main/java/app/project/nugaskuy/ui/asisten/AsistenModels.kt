package app.project.nugaskuy.ui.asisten

import java.util.UUID

sealed class AsistenAction {
    // Navigasi & Aksi Dasar
    data class BukaCatatan(val catatanId: Int, val kelasId: Int) : AsistenAction()
    data class BukaKelas(val kelasId: Int) : AsistenAction()
    data class BukaTugas(val tugasId: Int, val kelasId: Int) : AsistenAction()
    data class TambahCatatan(val kelasId: Int? = null) : AsistenAction()
    data class TambahTugas(val kelasId: Int? = null) : AsistenAction()
    data object MulaiFokus : AsistenAction()
    data object BukaNotifikasi : AsistenAction()
    data object TandaiSemuaNotifDibaca : AsistenAction()
    data object TambahKelas : AsistenAction()
    data object BukaProfil : AsistenAction()
    data object BukaKalender : AsistenAction()
    data object BukaTipsProduktif : AsistenAction()
    data object BatalAksi : AsistenAction()

    // Poin 1: Kelas (Hapus dengan konfirmasi)
    data class HapusKelasKonfirmasi(val kelasId: Int, val namaKelas: String) : AsistenAction()
    data class HapusKelas(val kelasId: Int, val namaKelas: String) : AsistenAction()

    // Poin 2: Tugas (Selesaikan & Hapus dengan konfirmasi)
    data class SelesaikanTugas(val tugasId: Int, val judulTugas: String) : AsistenAction()
    data class HapusTugasKonfirmasi(val tugasId: Int, val judulTugas: String) : AsistenAction()
    data class HapusTugas(val tugasId: Int, val judulTugas: String) : AsistenAction()

    // Poin 3: Catatan (Edit, Ekspor PDF, & Hapus dengan konfirmasi)
    data class EditCatatan(val catatanId: Int, val kelasId: Int) : AsistenAction()
    data class EksporCatatanPdf(val catatanId: Int, val kelasId: Int) : AsistenAction()
    data class HapusCatatanKonfirmasi(val catatanId: Int, val judulCatatan: String) : AsistenAction()
    data class HapusCatatan(val catatanId: Int, val judulCatatan: String) : AsistenAction()

    // Poin 4: Agenda & Pengingat (Tambah via form, Selesai/Batal, & Hapus dengan konfirmasi)
    data object BukaDialogTambahAgenda : AsistenAction()
    data class ToggleAgendaSelesai(val agendaId: Int, val judul: String, val targetSelesai: Boolean) : AsistenAction()
    data class HapusAgendaKonfirmasi(val agendaId: Int, val judul: String) : AsistenAction()
    data class HapusAgenda(val agendaId: Int, val judul: String) : AsistenAction()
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