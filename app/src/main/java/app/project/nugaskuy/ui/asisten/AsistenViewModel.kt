package app.project.nugaskuy.ui.asisten

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.notification.TaskNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.random.Random
import app.project.nugaskuy.BuildConfig

@HiltViewModel
class AsistenViewModel @Inject constructor(
    private val dao: ProduktifDao,
    private val sessionManager: SessionManager,
    private val notificationHelper: TaskNotificationHelper
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Halo! Aku Asisten NugasYuk! Mau cek aktivitas hari ini, kelola agenda, buka kalender, cari catatan, atau minta tips produktif?",
                isUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _pendingNavAction = MutableStateFlow<AsistenAction?>(null)
    val pendingNavAction: StateFlow<AsistenAction?> = _pendingNavAction.asStateFlow()

    private val _exportCatatanEvent = MutableStateFlow<Pair<CatatanEntity, String>?>(null)
    val exportCatatanEvent: StateFlow<Pair<CatatanEntity, String>?> = _exportCatatanEvent.asStateFlow()

    private val _showTambahAgendaDialog = MutableStateFlow(false)
    val showTambahAgendaDialog: StateFlow<Boolean> = _showTambahAgendaDialog.asStateFlow()

    private val dateFormat = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID"))
    private val jamFormat = SimpleDateFormat("HH.mm", Locale("id", "ID"))

    private val stopWords = setOf(
        "dimana", "di", "mana", "sih", "saya", "aku", "mau", "mencari", "cari",
        "carikan", "tolong", "ada", "gak", "nggak", "tidak", "yang", "dong",
        "deh", "ya", "kah", "apa", "saja", "lihat", "tampilkan",
        "cek", "info", "tentang", "soal", "materi", "catatan", "tugas", "kelas",
        "jadwal", "pr", "aja", "lagi", "ini", "itu", "file", "pdf",
        "link", "drive", "lampiran", "ruang", "besok", "hari", "terdekat",
        "daftar", "semua", "list", "punyaku", "milikku",
        "aktif", "selesai", "beres", "sudah", "agenda", "pengingat", "rutinan"
    )

    private val tipsProduktifList = listOf(
        "Teknik Pomodoro" to "Fokus 25 menit, lalu istirahat 5 menit. Ulangi 4 kali sebelum istirahat panjang. Pakai tab Fokus di NugasYuk! untuk memulainya.",
        "Prioritas Eisenhower" to "Bagi tugas ke 4 kuadran: Penting-Mendesak, Penting-Tidak Mendesak, Mendesak-Kurang Penting, dan Tunda.",
        "Active Recall" to "Uji dirimu tanpa melihat catatan. Tutup buku lalu tulis 3 poin penting dari materi yang baru dipelajari.",
        "Aturan 2 Menit" to "Kalau ada tugas kecil yang selesai kurang dari 2 menit, langsung kerjakan detik itu juga.",
        "Hindari Multitasking" to "Otak kurang efektif mengerjakan dua hal berat sekaligus. Selesaikan satu tugas sampai tuntas dulu.",
        "Time Blocking" to "Alokasikan blok jam tertentu di kalender untuk tugas spesifik, bukan cuma menulis daftar to-do panjang.",
        "Teknik Feynman" to "Jelaskan kembali materi dengan bahasa sederhana seolah mengajari teman agar cepat paham konsep sulit.",
        "Spaced Repetition" to "Ulangi materi di hari ke-1, ke-3, dan ke-7 supaya lebih awet di ingatan dibanding SKS.",
        "Istirahat Mata 20-20-20" to "Tiap 20 menit menatap layar, lihat objek sejauh 6 meter selama 20 detik agar mata tidak cepat lelah.",
        "Aturan 3 Tugas Utama" to "Pilih maksimal 3 target paling penting yang wajib beres hari ini, sisanya jadikan bonus."
    )

    fun clearPendingAction() {
        _pendingNavAction.value = null
    }

    fun clearExportCatatanEvent() {
        _exportCatatanEvent.value = null
    }

    fun dismissTambahAgendaDialog() {
        _showTambahAgendaDialog.value = false
    }

    fun tambahAgenda(
        judul: String,
        kategori: String,
        tanggalMillis: Long,
        catatan: String,
        isRutinan: Boolean,
        hariRutinan: String
    ) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val newAgenda = AgendaEntity(
                userId = userId,
                judul = judul.trim(),
                kategori = kategori,
                tanggalTimestamp = tanggalMillis,
                catatan = catatan.trim(),
                isRutinan = isRutinan,
                hariRutinan = if (isRutinan) hariRutinan else "",
                isSelesai = false
            )
            val insertedId = dao.insertAgenda(newAgenda)
            val savedAgenda = newAgenda.copy(id = insertedId.toInt())
            notificationHelper.scheduleAgendaReminder(savedAgenda)

            val katLabel = formatKategoriLabel(savedAgenda.kategori)
            val jadwalLabel = if (savedAgenda.isRutinan) {
                "Tiap ${formatHariRutinan(savedAgenda.hariRutinan)} • ${jamFormat.format(Date(savedAgenda.tanggalTimestamp))}"
            } else {
                dateFormat.format(Date(savedAgenda.tanggalTimestamp))
            }

            _showTambahAgendaDialog.value = false
            appendMessage(
                ChatMessage(
                    text = "Agenda \"${savedAgenda.judul}\" ($katLabel) berhasil ditambahkan dan pengingat sudah dijadwalkan!\nJadwal: $jadwalLabel",
                    isUser = false,
                    quickActions = listOf(
                        "Buka Kalender" to AsistenAction.BukaKalender,
                        "Tambah Agenda Lagi" to AsistenAction.BukaDialogTambahAgenda
                    )
                )
            )
        }
    }

    fun executeAction(action: AsistenAction) {
        when (action) {
            is AsistenAction.TandaiSemuaNotifDibaca -> markAllNotificationsRead()
            is AsistenAction.BukaDialogTambahAgenda -> _showTambahAgendaDialog.value = true

            // --- Konfirmasi Hapus ---
            is AsistenAction.HapusKelasKonfirmasi -> {
                appendMessage(
                    ChatMessage(
                        text = "Yakin ingin menghapus kelas \"${action.namaKelas}\"? Semua tugas dan catatan di dalamnya mungkin ikut terhapus.",
                        isUser = false,
                        quickActions = listOf(
                            "Ya, Hapus Kelas" to AsistenAction.HapusKelas(action.kelasId, action.namaKelas),
                            "Batal" to AsistenAction.BatalAksi
                        )
                    )
                )
            }
            is AsistenAction.HapusTugasKonfirmasi -> {
                appendMessage(
                    ChatMessage(
                        text = "Yakin ingin menghapus tugas \"${action.judulTugas}\"?",
                        isUser = false,
                        quickActions = listOf(
                            "Ya, Hapus Tugas" to AsistenAction.HapusTugas(action.tugasId, action.judulTugas),
                            "Batal" to AsistenAction.BatalAksi
                        )
                    )
                )
            }
            is AsistenAction.HapusCatatanKonfirmasi -> {
                appendMessage(
                    ChatMessage(
                        text = "Yakin ingin menghapus catatan \"${action.judulCatatan}\"?",
                        isUser = false,
                        quickActions = listOf(
                            "Ya, Hapus Catatan" to AsistenAction.HapusCatatan(action.catatanId, action.judulCatatan),
                            "Batal" to AsistenAction.BatalAksi
                        )
                    )
                )
            }
            is AsistenAction.HapusAgendaKonfirmasi -> {
                appendMessage(
                    ChatMessage(
                        text = "Yakin ingin menghapus agenda \"${action.judul}\"? Pengingatnya juga akan dibatalkan.",
                        isUser = false,
                        quickActions = listOf(
                            "Ya, Hapus Agenda" to AsistenAction.HapusAgenda(action.agendaId, action.judul),
                            "Batal" to AsistenAction.BatalAksi
                        )
                    )
                )
            }
            is AsistenAction.BatalAksi -> {
                appendMessage(
                    ChatMessage(
                        text = "Oke, aksi dibatalkan. Tidak ada data yang dihapus.",
                        isUser = false
                    )
                )
            }

            // --- Eksekusi Database & Ekspor PDF ---
            is AsistenAction.HapusKelas -> deleteKelasById(action.kelasId, action.namaKelas)
            is AsistenAction.SelesaikanTugas -> completeTugasById(action.tugasId, action.judulTugas)
            is AsistenAction.HapusTugas -> deleteTugasById(action.tugasId, action.judulTugas)
            is AsistenAction.HapusCatatan -> deleteCatatanById(action.catatanId, action.judulCatatan)
            is AsistenAction.ToggleAgendaSelesai -> toggleAgendaById(action.agendaId, action.judul, action.targetSelesai)
            is AsistenAction.HapusAgenda -> deleteAgendaById(action.agendaId, action.judul)
            is AsistenAction.EksporCatatanPdf -> triggerExportCatatanPdf(action.catatanId, action.kelasId)

            // --- Navigasi ---
            else -> _pendingNavAction.value = action
        }
    }

    fun sendMessage(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return

        appendMessage(ChatMessage(text = input, isUser = true))

        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first()
            if (userId == null) {
                appendMessage(
                    ChatMessage(
                        text = "Sesi login tidak ditemukan. Silakan login ulang terlebih dahulu.",
                        isUser = false
                    )
                )
                return@launch
            }
            val reply = processQuery(input, userId)
            appendMessage(reply)
        }
    }

    private fun markAllNotificationsRead() {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            dao.markAllNotifikasiAsRead(userId)
            appendMessage(
                ChatMessage(
                    text = "Semua notifikasi sudah ditandai dibaca.",
                    isUser = false
                )
            )
        }
    }

    private fun deleteKelasById(kelasId: Int, namaKelas: String) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getKelasByUserSync(userId).firstOrNull { it.id == kelasId }
            if (target != null) {
                dao.deleteKelas(target)
                appendMessage(ChatMessage(text = "Kelas \"$namaKelas\" berhasil dihapus.", isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Kelas \"$namaKelas\" sudah tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun completeTugasById(tugasId: Int, judulTugas: String) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getTugasByUser(userId).first().firstOrNull { it.id == tugasId }
            if (target != null) {
                dao.updateTugas(target.copy(isSelesai = true))
                appendMessage(ChatMessage(text = "Keren! Tugas \"$judulTugas\" sudah ditandai selesai.", isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Tugas \"$judulTugas\" tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun deleteTugasById(tugasId: Int, judulTugas: String) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getTugasByUser(userId).first().firstOrNull { it.id == tugasId }
            if (target != null) {
                dao.deleteTugas(target)
                appendMessage(ChatMessage(text = "Tugas \"$judulTugas\" berhasil dihapus.", isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Tugas \"$judulTugas\" sudah tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun deleteCatatanById(catatanId: Int, judulCatatan: String) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getCatatanByUserSync(userId).firstOrNull { it.id == catatanId }
            if (target != null) {
                dao.deleteCatatan(target)
                appendMessage(ChatMessage(text = "Catatan \"$judulCatatan\" berhasil dihapus.", isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Catatan \"$judulCatatan\" sudah tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun toggleAgendaById(agendaId: Int, judul: String, targetSelesai: Boolean) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getAgendaByUser(userId).first().firstOrNull { it.id == agendaId }
            if (target != null) {
                val updated = target.copy(isSelesai = targetSelesai)
                dao.updateAgenda(updated)
                if (updated.isSelesai && !updated.isRutinan) {
                    notificationHelper.cancelAgendaReminder(updated.id)
                } else {
                    notificationHelper.scheduleAgendaReminder(updated)
                }
                val pesan = if (targetSelesai) {
                    "Agenda \"$judul\" ditandai selesai."
                } else {
                    "Agenda \"$judul\" dikembalikan ke aktif dan pengingat diaktifkan lagi."
                }
                appendMessage(ChatMessage(text = pesan, isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Agenda \"$judul\" tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun deleteAgendaById(agendaId: Int, judul: String) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val target = dao.getAgendaByUser(userId).first().firstOrNull { it.id == agendaId }
            if (target != null) {
                notificationHelper.cancelAgendaReminder(target.id)
                dao.deleteAgenda(target)
                appendMessage(ChatMessage(text = "Agenda \"$judul\" dan pengingatnya berhasil dihapus.", isUser = false))
            } else {
                appendMessage(ChatMessage(text = "Agenda \"$judul\" sudah tidak ditemukan.", isUser = false))
            }
        }
    }

    private fun triggerExportCatatanPdf(catatanId: Int, kelasId: Int) {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.first() ?: return@launch
            val catatan = dao.getCatatanByUserSync(userId).firstOrNull { it.id == catatanId }
            if (catatan == null) {
                appendMessage(ChatMessage(text = "Catatan tidak ditemukan untuk diekspor.", isUser = false))
                return@launch
            }
            val kelasMap = dao.getKelasByUserSync(userId).associateBy { it.id }
            val kategori = if (kelasId == 0) "Catatan Umum" else (kelasMap[kelasId]?.namaKelas ?: "Kelas")
            _exportCatatanEvent.value = catatan to kategori
            appendMessage(ChatMessage(text = "Membuka ekspor PDF untuk catatan \"${catatan.judulCatatan}\"...", isUser = false))
        }
    }

    private fun appendMessage(msg: ChatMessage) {
        _messages.update { it + msg }
    }

    private suspend fun processQuery(input: String, userId: Int): ChatMessage {
        val lower = input.lowercase(Locale.getDefault())
        val kelasList = dao.getKelasByUserSync(userId)
        val kelasMap = kelasList.associateBy { it.id }

        // Batal Aksi
        val isCancelIntent = listOf(
            "batal", "tidak jadi", "gak jadi", "ga jadi", "nggak jadi",
            "gak jadi deh", "cancel", "jangan", "urung"
        ).any { lower == it || lower.startsWith("$it ") || lower.contains("tidak jadi") || lower.contains("gak jadi") }

        if (isCancelIntent) {
            return ChatMessage(
                text = "Oke, aksi dibatalkan. Tidak ada data yang dihapus.",
                isUser = false
            )
        }

        val isAskingHow = listOf(
            "cara", "gimana", "bagaimana", "apa itu", "itu apa", "apa saja",
            "jelaskan", "penjelasan", "panduan", "tutorial", "langkah",
            "fungsi", "kegunaan", "dimana", "di mana", "bisa apa"
        ).any { lower.contains(it) }

        val isAddIntent = listOf(
            "tambah", "nambah", "buat", "muat", "bikin", "mbikin",
            "tulis", "nulis", "mencatat", "nyatat", "catatan baru",
            "input", "masukin", "masukkan", "memasukkan", "simpan", "nyimpan"
        ).any { lower.contains(it) }

        val isEditIntent = listOf("edit", "mengedit", "ubah", "mengubah", "ganti", "mengganti", "revisi").any { lower.contains(it) }
        val isDeleteIntent = listOf("hapus", "menghapus", "delete", "buang", "membuang").any { lower.contains(it) }
        val isDoneIntent = listOf("bereskan", "beres", "selesaikan", "menyelesaikan", "tandai selesai", "done", "kelar").any { lower.contains(it) }
        val isUndoneIntent = listOf("batal selesai", "belum selesai", "aktifkan lagi", "kembalikan").any { lower.contains(it) }
        val isExportIntent = listOf("ekspor", "export", "pdf", "cetak", "print", "unduh", "download").any { lower.contains(it) }

        val isKelasTarget = listOf("kelas", "matkul", "mata kuliah").any { lower.contains(it) }
        val isTugasTarget = listOf("tugas", "pr", "assignment").any { lower.contains(it) }
        val isCatatanTarget = listOf("catatan", "note", "rangkuman").any { lower.contains(it) }
        val isAgendaTarget = listOf("agenda", "pengingat", "rutinan", "uh", "uts", "uas", "pribadi").any {
            Regex("\\b$it\\b").containsMatchIn(lower)
        }

        // --- FITUR BARU 1: NAVIGASI KALENDER ---
        if (lower.contains("kalender") || lower.contains("calendar")) {
            return ChatMessage(
                text = "Siap! Tekan tombol di bawah untuk langsung membuka halaman Kalender lengkap NugasYuk!.",
                isUser = false,
                quickActions = listOf("Buka Kalender" to AsistenAction.BukaKalender)
            )
        }

        // --- FITUR BARU 2: TIPS PRODUKTIVITAS ---
        if (listOf("tips", "tip", "produktif", "produktivitas", "saran belajar", "motivasi belajar").any { lower.contains(it) }) {
            val (judul, deskripsi) = tipsProduktifList[Random.nextInt(tipsProduktifList.size)]
            return ChatMessage(
                text = "💡 Tip Produktif: $judul\n\n$deskripsi",
                isUser = false,
                quickActions = listOf(
                    "Lihat Semua Tips" to AsistenAction.BukaTipsProduktif,
                    "Mulai Sesi Fokus" to AsistenAction.MulaiFokus
                )
            )
        }

        // --- FITUR BARU 3: CEK JADWAL & AKTIVITAS HARI INI (Gabungan Kelas + Agenda + Tugas) ---
        val isAktivitasHariIni = (lower.contains("aktivitas") || lower.contains("kegiatan") ||
                lower.contains("jadwal hari ini") || lower.contains("agenda hari ini") ||
                lower.contains("hari ini ada apa")) && !isAddIntent && !isDeleteIntent && !isDoneIntent

        if (isAktivitasHariIni) {
            val nowCal = Calendar.getInstance()
            val todayYear = nowCal.get(Calendar.YEAR)
            val todayDayOfYear = nowCal.get(Calendar.DAY_OF_YEAR)
            val todayDayOfWeek = nowCal.get(Calendar.DAY_OF_WEEK)
            val todayKelasDay = calendarDayToEntityDay(todayDayOfWeek)

            data class GabunganItem(val sortMin: Int, val card: AsistenCardItem)
            val gabungan = mutableListOf<GabunganItem>()

            // 1. Kelas hari ini
            kelasList.filter { it.isAktif && it.jadwalHari == todayKelasDay }.forEach { k ->
                val jam = k.jadwalJamMulai?.replace(":", ".") ?: "00.00"
                val parts = jam.split(".")
                val min = (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (parts.getOrNull(1)?.toIntOrNull() ?: 0)
                val ruang = if (!k.ruangan.isNullOrBlank()) " • Ruang ${k.ruangan}" else ""
                gabungan.add(
                    GabunganItem(
                        min,
                        AsistenCardItem(
                            title = "$jam — ${k.namaKelas}",
                            subtitle = "Kelas • ${k.namaDosen}$ruang",
                            badge = "Kelas",
                            action = AsistenAction.BukaKelas(k.id)
                        )
                    )
                )
            }

            // 2. Agenda hari ini (sekali jalan & rutinan)
            val agendaList = dao.getAgendaByUser(userId).first()
            agendaList.filter { item ->
                if (item.isRutinan) {
                    item.hariRutinan.split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .contains(todayDayOfWeek)
                } else {
                    val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
                    c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
                }
            }.forEach { item ->
                val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
                val min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                val jam = jamFormat.format(c.time)
                val katLabel = formatKategoriLabel(item.kategori)
                val prefix = if (item.isRutinan) "Rutinan • " else ""
                val status = if (item.isSelesai) " • Selesai" else ""
                val catatan = if (item.catatan.isNotBlank()) " • ${item.catatan}" else ""
                gabungan.add(
                    GabunganItem(
                        min,
                        AsistenCardItem(
                            title = "$jam — ${item.judul}",
                            subtitle = "$prefix$katLabel$status$catatan",
                            badge = if (item.isSelesai) "Selesai" else katLabel,
                            action = AsistenAction.ToggleAgendaSelesai(item.id, item.judul, !item.isSelesai)
                        )
                    )
                )
            }

            // 3. Deadline tugas hari ini
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfToday = startOfToday + (24L * 60 * 60 * 1000) - 1

            dao.getTugasByUser(userId).first()
                .filter { it.deadlineTimestamp in startOfToday..endOfToday }
                .forEach { t ->
                    val c = Calendar.getInstance().apply { timeInMillis = t.deadlineTimestamp }
                    val min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                    val jam = jamFormat.format(c.time)
                    val status = if (t.isSelesai) "Sudah Beres" else "Deadline"
                    gabungan.add(
                        GabunganItem(
                            min,
                            AsistenCardItem(
                                title = "$jam — ${t.judulTugas}",
                                subtitle = "$status • ${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"}",
                                badge = if (t.isSelesai) "Selesai" else "Tugas",
                                action = AsistenAction.BukaTugas(t.id, t.kelasId)
                            )
                        )
                    )
                }

            val sorted = gabungan.sortedBy { it.sortMin }.map { it.card }
            return if (sorted.isEmpty()) {
                ChatMessage(
                    text = "Belum ada kelas, agenda, atau deadline tugas untuk hari ini. Mau tambah agenda baru?",
                    isUser = false,
                    quickActions = listOf(
                        "Tambah Agenda" to AsistenAction.BukaDialogTambahAgenda,
                        "Buka Kalender" to AsistenAction.BukaKalender
                    )
                )
            } else {
                ChatMessage(
                    text = "Ini ringkasan jadwal & aktivitas hari ini (${sorted.size} item):",
                    isUser = false,
                    cards = sorted,
                    quickActions = listOf(
                        "Buka Kalender" to AsistenAction.BukaKalender,
                        "Tambah Agenda" to AsistenAction.BukaDialogTambahAgenda
                    )
                )
            }
        }

        // --- FITUR BARU 4: KELOLA AGENDA & PENGINGAT ---
        if (isAgendaTarget) {
            if (isAddIntent) {
                return ChatMessage(
                    text = "Siap! Tekan tombol di bawah untuk mengisi form agenda baru (bisa sekali jalan atau rutinan mingguan).",
                    isUser = false,
                    quickActions = listOf("Isi Form Agenda" to AsistenAction.BukaDialogTambahAgenda)
                )
            }

            val allAgenda = dao.getAgendaByUser(userId).first()

            if (isDeleteIntent) {
                if (allAgenda.isEmpty()) {
                    return ChatMessage(text = "Belum ada agenda yang bisa dihapus.", isUser = false)
                }
                val kw = extractKeyword(lower)
                    .replace(Regex("\\b(hapus|menghapus|delete|buang)\\b"), "").trim()
                val matched = if (kw.isBlank()) allAgenda.take(10) else allAgenda.filter {
                    it.judul.contains(kw, true) || it.catatan.contains(kw, true)
                }.ifEmpty { allAgenda.take(10) }

                return ChatMessage(
                    text = "Pilih agenda yang ingin dihapus:",
                    isUser = false,
                    cards = matched.map { ag ->
                        val katLabel = formatKategoriLabel(ag.kategori)
                        val info = if (ag.isRutinan) {
                            "Rutinan • Tiap ${formatHariRutinan(ag.hariRutinan)}"
                        } else {
                            dateFormat.format(Date(ag.tanggalTimestamp))
                        }
                        AsistenCardItem(
                            title = ag.judul,
                            subtitle = "$katLabel • $info",
                            badge = "Hapus",
                            action = AsistenAction.HapusAgendaKonfirmasi(ag.id, ag.judul)
                        )
                    }
                )
            }

            if (isDoneIntent || isUndoneIntent) {
                val targetSelesai = !isUndoneIntent
                val pool = allAgenda.filter { it.isSelesai != targetSelesai }
                if (pool.isEmpty()) {
                    return ChatMessage(
                        text = if (targetSelesai) "Semua agendamu sudah ditandai selesai!" else "Tidak ada agenda selesai yang bisa dikembalikan.",
                        isUser = false
                    )
                }
                val kw = extractKeyword(lower)
                    .replace(Regex("\\b(bereskan|beres|selesaikan|menyelesaikan|tandai|selesai|done|kelar|batal|belum|aktifkan|kembalikan)\\b"), "")
                    .trim()
                val matched = if (kw.isBlank()) pool.take(10) else pool.filter {
                    it.judul.contains(kw, true) || it.catatan.contains(kw, true)
                }.ifEmpty { pool.take(10) }

                return ChatMessage(
                    text = if (targetSelesai) "Pilih agenda yang ingin ditandai selesai:" else "Pilih agenda yang ingin dibatalkan selesainya:",
                    isUser = false,
                    cards = matched.map { ag ->
                        AsistenCardItem(
                            title = ag.judul,
                            subtitle = "${formatKategoriLabel(ag.kategori)} • ${if (ag.isRutinan) "Rutinan" else dateFormat.format(Date(ag.tanggalTimestamp))}",
                            badge = if (targetSelesai) "Selesaikan" else "Aktifkan",
                            action = AsistenAction.ToggleAgendaSelesai(ag.id, ag.judul, targetSelesai)
                        )
                    }
                )
            }

            // Cek / filter daftar agenda
            val filterKategori = when {
                Regex("\\buh\\b").containsMatchIn(lower) -> "UH"
                Regex("\\buts\\b").containsMatchIn(lower) -> "UTS"
                Regex("\\buas\\b").containsMatchIn(lower) -> "UAS"
                lower.contains("pribadi") -> "PRIBADI"
                else -> null
            }
            val onlyRutinan = lower.contains("rutinan") || lower.contains("rutin")
            val kw = extractKeyword(lower)

            val filtered = when {
                onlyRutinan -> allAgenda.filter { it.isRutinan }
                filterKategori != null -> allAgenda.filter { it.kategori.equals(filterKategori, true) }
                kw.isNotBlank() -> allAgenda.filter {
                    it.judul.contains(kw, true) || it.catatan.contains(kw, true)
                }
                else -> allAgenda
            }

            return if (filtered.isEmpty()) {
                ChatMessage(
                    text = "Belum ada agenda yang cocok. Mau tambah agenda baru sekarang?",
                    isUser = false,
                    quickActions = listOf(
                        "Tambah Agenda" to AsistenAction.BukaDialogTambahAgenda,
                        "Buka Kalender" to AsistenAction.BukaKalender
                    )
                )
            } else {
                ChatMessage(
                    text = "Ketemu ${filtered.size} agenda (ketuk kartu untuk tandai selesai / batal selesai):",
                    isUser = false,
                    cards = filtered.map { ag ->
                        val katLabel = formatKategoriLabel(ag.kategori)
                        val jadwal = if (ag.isRutinan) {
                            "Tiap ${formatHariRutinan(ag.hariRutinan)} • ${jamFormat.format(Date(ag.tanggalTimestamp))}"
                        } else {
                            dateFormat.format(Date(ag.tanggalTimestamp))
                        }
                        val status = if (ag.isSelesai) "Selesai" else "Aktif"
                        AsistenCardItem(
                            title = ag.judul,
                            subtitle = "$status • $katLabel • $jadwal",
                            badge = if (ag.isSelesai) "Selesai" else katLabel,
                            action = AsistenAction.ToggleAgendaSelesai(ag.id, ag.judul, !ag.isSelesai)
                        )
                    },
                    quickActions = listOf(
                        "Tambah Agenda" to AsistenAction.BukaDialogTambahAgenda,
                        "Buka Kalender" to AsistenAction.BukaKalender
                    )
                )
            }
        }

        // 0. Panduan & FAQ Aplikasi NugasYuk
        val isReportBugIntent = listOf(
            "lapor", "melapor", "laporkan", "bug", "error", "eror",
            "masalah", "kendala", "crash", "rusak", "gangguan",
            "feedback", "saran", "issue", "komplain", "keluhan"
        ).any { lower.contains(it) }

        if (isReportBugIntent) {
            return ChatMessage(
                text = "Cara melaporkan masalah atau bug:\n" +
                        "1. Buka tab Profil di navigasi bawah.\n" +
                        "2. Gulir ke bagian \"Informasi Aplikasi\".\n" +
                        "3. Tekan menu \"Laporkan Masalah / Bug\".\n" +
                        "4. Pilih jalur laporan:\n" +
                        "   • GitHub Issues (browser dengan format otomatis).\n" +
                        "   • Kirim Email (langsung membuka Gmail ke nugasyuksupport@gmail.com dengan format siap kirim).\n\n" +
                        "Sertakan deskripsi singkat agar masalah lebih cepat diperbaiki.",
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        val isLogoutIntent = listOf("logout", "log out", "keluar akun", "keluar dari akun", "sign out").any {
            lower.contains(it)
        } || (isAskingHow && lower.contains("keluar"))

        if (isLogoutIntent) {
            return ChatMessage(
                text = "Cara keluar (logout) dari akun:\n" +
                        "1. Buka tab Profil di navigasi bawah.\n" +
                        "2. Gulir ke bagian paling bawah lalu tekan tombol \"Keluar dari Akun\".\n" +
                        "3. Konfirmasi dengan menekan \"Keluar\".\n\n" +
                        "Tenang saja, data tugas, kelas, dan catatanmu tetap tersimpan aman secara lokal di perangkat ini.",
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        if (listOf("hapus akun", "menghapus akun", "delete akun", "reset akun", "reset tamu", "reset data tamu").any { lower.contains(it) }) {
            return ChatMessage(
                text = "Cara menghapus akun permanen / reset data akun tamu:\n" +
                        "1. Buka tab Profil → tekan menu \"Edit Profil\".\n" +
                        "2. Gulir ke bagian \"Zona Berbahaya\".\n" +
                        "3. Tekan \"Hapus Akun Permanen\" (atau \"Reset Data Akun Tamu\" untuk Mode Tamu).\n" +
                        "4. Ketik kalimat konfirmasi dengan tepat lalu konfirmasi.\n\n" +
                        "Perhatian: Tindakan ini akan menghapus seluruh kelas, tugas, catatan, riwayat Pomodoro, dan notifikasi secara permanen.",
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        val isPomodoroSettingIntent = listOf("pomodoro", "fokus", "timer").any { lower.contains(it) } &&
                listOf("atur", "mengatur", "setting", "ubah", "ganti", "durasi", "menit", "suara", "bunyi", "matikan", "nyalakan", "nonaktif", "aktif", "siklus").any {
                    lower.contains(it)
                }

        if (isPomodoroSettingIntent) {
            val isVoiceOnly = listOf("suara", "bunyi", "voice", "mute", "bisu").any { lower.contains(it) }
            val text = if (isVoiceOnly) {
                "Cara menyalakan / mematikan pengingat suara Pomodoro:\n" +
                        "1. Buka tab Fokus di navigasi bawah.\n" +
                        "2. Tekan tombol \"Atur\" di pojok kanan atas.\n" +
                        "3. Gulir ke bawah lalu atur sakelar \"Pengingat Suara Berkala\".\n" +
                        "4. Tekan \"Terapkan\" untuk menyimpan."
            } else {
                "Cara mengatur durasi, sesi, & suara Pomodoro:\n" +
                        "1. Buka tab Fokus di navigasi bawah.\n" +
                        "2. Tekan tombol \"Atur\" di pojok kanan atas.\n" +
                        "3. Pilih jumlah Sesi (1–4 Sesi), Durasi Sesi Fokus (15/25/45/60m), Durasi Istirahat (5/10/15m), dan sakelar Pengingat Suara Berkala.\n" +
                        "4. Tekan \"Terapkan\" untuk menyimpan pengaturan."
            }
            return ChatMessage(
                text = text,
                isUser = false,
                quickActions = listOf("Buka Fokus" to AsistenAction.MulaiFokus)
            )
        }

        val isToggleNotif = listOf(
            "matikan", "mematikan", "matiin", "nonaktif", "menonaktifkan",
            "nyalakan", "menyalakan", "nyalain", "aktif", "mengaktifkan",
            "bisukan", "mute", "toggle", "on off", "getar"
        ).any { lower.contains(it) }

        if (lower.contains("notif") && isToggleNotif) {
            return ChatMessage(
                text = "Cara menyalakan / mematikan notifikasi & getar:\n" +
                        "1. Buka tab Profil → menu \"Pengaturan Notifikasi\".\n" +
                        "2. Kamu bisa mengatur sakelar:\n" +
                        "   • Pengingat Tenggat & Terlambat\n" +
                        "   • Notifikasi Tugas Selesai\n" +
                        "   • Notifikasi Fokus Pomodoro\n" +
                        "   • Getar Perangkat\n\n" +
                        "Jika notifikasi tetap tidak muncul, pastikan izin notifikasi NugasYuk! sudah aktif di Pengaturan HP.",
                isUser = false,
                quickActions = listOf(
                    "Buka Profil" to AsistenAction.BukaProfil,
                    "Buka Notifikasi" to AsistenAction.BukaNotifikasi
                )
            )
        }

        val isFotoIntent = listOf("foto", "photo", "avatar", "pp", "gambar profil").any { lower.contains(it) }
        val isPasswordIntent = listOf("password", "kata sandi", "sandi").any { lower.contains(it) }
        val isEditProfilIntent = listOf(
            "edit profil", "ubah profil", "mengubah profil", "ngedit profil",
            "ganti nama", "ubah nama", "mengubah nama", "ganti foto", "ubah foto"
        ).any { lower.contains(it) } ||
                (lower.contains("nama") && !isAddIntent && listOf("ubah", "ganti", "edit", "mengubah", "mengganti").any { lower.contains(it) })

        if (isFotoIntent || isPasswordIntent || isEditProfilIntent) {
            val infoText = when {
                isFotoIntent && !isPasswordIntent && !lower.contains("nama") -> {
                    "Cara mengubah foto profil:\n" +
                            "1. Buka tab Profil → tekan menu \"Edit Profil\".\n" +
                            "2. Ketuk foto profil atau ikon kamera untuk memilih gambar dari galeri.\n" +
                            "3. Tekan \"Simpan Perubahan Profil\"."
                }
                isPasswordIntent -> {
                    "Cara mengubah kata sandi (password) akun:\n" +
                            "1. Buka tab Profil → tekan menu \"Edit Profil\".\n" +
                            "2. Isi \"Kata Sandi Baru\" dan \"Konfirmasi Sandi Baru\". (Catatan: fitur ubah sandi tidak tersedia pada Mode Tamu.)\n" +
                            "3. Tekan \"Simpan Perubahan Profil\"."
                }
                else -> {
                    "Cara mengedit profil:\n" +
                            "1. Buka tab Profil → tekan menu \"Edit Profil\".\n" +
                            "2. Ubah foto profil, \"Nama Lengkap\", atau kata sandi baru jika diperlukan.\n" +
                            "3. Tekan \"Simpan Perubahan Profil\"."
                }
            }
            return ChatMessage(
                text = infoText,
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        if (isAskingHow && isAddIntent) {
            when {
                isCatatanTarget -> {
                    return ChatMessage(
                        text = "Cara menambahkan catatan baru:\n" +
                                "• Catatan Umum: Buka tab Fokus → bagian Catatan Cepat → tekan '+ Catatan Baru' (saat target Belajar Umum).\n" +
                                "• Catatan Kelas: Buka tab Kelasku → pilih kelas → tambah catatan di dalam Detail Kelas.\n" +
                                "• Bisa juga langsung ketik \"tambah catatan umum\" di asisten ini.",
                        isUser = false,
                        quickActions = listOf("Buat Catatan Umum" to AsistenAction.TambahCatatan(0))
                    )
                }
                isTugasTarget -> {
                    return ChatMessage(
                        text = "Cara menambahkan tugas baru:\n" +
                                "1. Buka tab Kelasku lalu pilih mata kuliah yang dituju.\n" +
                                "2. Di halaman Detail Kelas, pilih bagian Tugas lalu tekan tombol tambah (+).\n" +
                                "3. Isi judul, deskripsi, prioritas, deadline, serta lampiran PDF/link Drive jika ada.\n" +
                                "4. Simpan tugasmu.",
                        isUser = false,
                        quickActions = listOf("Tambah Tugas" to AsistenAction.TambahTugas(kelasList.firstOrNull()?.id))
                    )
                }
                isKelasTarget -> {
                    return ChatMessage(
                        text = "Cara menambahkan kelas baru:\n" +
                                "1. Buka tab Kelasku di navigasi bawah (atau tombol Tambah Kelas di Beranda).\n" +
                                "2. Tekan tombol tambah (+) untuk membuka form kelas.\n" +
                                "3. Isi nama kelas, dosen, semester, ruangan, jadwal, dan pilih warna label.\n" +
                                "4. Simpan — kelas langsung muncul di daftar Kelasku.",
                        isUser = false,
                        quickActions = listOf("Tambah Kelas Baru" to AsistenAction.TambahKelas)
                    )
                }
            }
        }

        if (listOf("mode gelap", "dark mode", "mode terang", "light mode", "tema", "tampilan", "gelap terang").any { lower.contains(it) }) {
            return ChatMessage(
                text = "Cara mengubah Mode Gelap / Terang:\n" +
                        "1. Buka tab Profil di navigasi bawah.\n" +
                        "2. Di bagian \"Preferensi Aplikasi\", geser sakelar \"Mode Gelap\" untuk beralih antara mode gelap dan terang.",
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        if (listOf("tentang nugasyuk", "lisensi", "kebijakan privasi", "pengembang", "developer", "versi aplikasi", "versi").any { lower.contains(it) }) {
            return ChatMessage(
                text = "Informasi Aplikasi NugasYuk!:\n" +
                        "• Versi: v${BuildConfig.VERSION_NAME} (offline-first berbasis Room Database)\n" +
                        "• Pengembang: Tim 3 — Teknik Informatika UIN Sunan Gunung Djati Bandung\n" +
                        "• Lisensi Pengguna & Kebijakan Privasi bisa dilihat di tab Profil → \"Tentang NugasYuk\".",
                isUser = false,
                quickActions = listOf("Buka Profil" to AsistenAction.BukaProfil)
            )
        }

        if (listOf("profil", "profile", "akun").any { lower.contains(it) }) {
            return ChatMessage(
                text = "Di tab Profil, kamu bisa:\n" +
                        "• Mengaktifkan/mematikan \"Mode Gelap\".\n" +
                        "• Mengatur pengingat di \"Pengaturan Notifikasi\".\n" +
                        "• Mengubah nama, foto, kata sandi, atau hapus akun/reset tamu di \"Edit Profil\".\n" +
                        "• Melihat \"Tentang NugasYuk\", Versi Aplikasi (v${BuildConfig.VERSION_NAME}), dan info Pengembang.\n" +
                        "• Melaporkan error atau saran di \"Laporkan Masalah / Bug\".\n" +
                        "• Tekan \"Keluar dari Akun\" untuk logout.",
                isUser = false,
                quickActions = listOf(
                    "Buka Profil" to AsistenAction.BukaProfil,
                    "Buka Notifikasi" to AsistenAction.BukaNotifikasi
                )
            )
        }

        if (isAskingHow && lower.contains("notif")) {
            return ChatMessage(
                text = "Cara melihat & mengelola notifikasi:\n" +
                        "1. Tekan ikon lonceng di Beranda/Profil untuk membuka daftar notifikasi.\n" +
                        "2. Untuk menyalakan/mematikan jenis pengingat, buka tab Profil → \"Pengaturan Notifikasi\".\n" +
                        "3. Di asisten ini, kamu juga bisa ketik \"tandai semua dibaca\" untuk membersihkan notifikasi.",
                isUser = false,
                quickActions = listOf(
                    "Buka Notifikasi" to AsistenAction.BukaNotifikasi,
                    "Buka Profil" to AsistenAction.BukaProfil
                )
            )
        }

        if (isAskingHow && listOf("pomodoro", "fokus", "timer").any { lower.contains(it) }) {
            return ChatMessage(
                text = "Pomodoro (Mode Fokus) membantu kamu belajar lebih terarah dengan pembagian waktu kerja dan istirahat:\n" +
                        "• Sesi Fokus: Waktu konsentrasi penuh (bisa diatur 15, 25, 45, atau 60 menit).\n" +
                        "• Sesi Istirahat: Waktu rehat sejenak (5, 10, atau 15 menit).\n" +
                        "• Atur Sesi: Tekan tombol \"Atur\" di pojok kanan atas untuk memilih 1–4 siklus sesi dan mengatur Pengingat Suara Berkala.\n" +
                        "• Pilih target Belajar Umum atau mata kuliah tertentu, lengkap dengan Catatan Cepat di bawah timer.",
                isUser = false,
                quickActions = listOf("Mulai Sesi Fokus" to AsistenAction.MulaiFokus)
            )
        }

        if (lower.contains("fitur") || (isAskingHow && lower.contains("nugasyuk")) ||
            listOf("bisa apa", "bantuan", "menu apa").any { lower.contains(it) }
        ) {
            return ChatMessage(
                text = "Berikut fitur utama di aplikasi NugasYuk!:\n" +
                        "• Beranda & Kalender: Ringkasan jadwal, aktivitas harian, agenda & pengingat.\n" +
                        "• Kelasku: Kelola mata kuliah, tugas (deadline & lampiran PDF/Drive), dan catatan kelas.\n" +
                        "• Fokus (Pomodoro): Timer belajar fleksibel dengan pengingat suara & Catatan Cepat.\n" +
                        "• Riwayat: Pantau progres tugas selesai dan sesi belajarmu.\n" +
                        "• Profil & Tips Produktif: Mode Gelap, Pengaturan Notifikasi, Edit Profil, dan kumpulan tips belajar.\n" +
                        "• Asisten NugasYuk!: Cek aktivitas hari ini, kelola agenda, buka kalender, cari catatan, & tips produktif.",
                isUser = false,
                quickActions = listOf(
                    "Buka Kalender" to AsistenAction.BukaKalender,
                    "Tips Produktif" to AsistenAction.BukaTipsProduktif
                )
            )
        }

        val isListKelasIntent = isKelasTarget &&
                listOf("daftar", "semua", "list", "lihat", "tampilkan", "aktif", "beres", "selesai").any { lower.contains(it) } &&
                !lower.contains("hari ini") && !lower.contains("besok") && !lower.contains("jadwal")

        if (isListKelasIntent && !isAddIntent && !isEditIntent && !isDeleteIntent) {
            val showOnlyAktif = lower.contains("aktif")
            val showOnlySelesai = listOf("selesai", "beres").any { lower.contains(it) }
            val filteredKelas = when {
                showOnlyAktif -> kelasList.filter { it.isAktif }
                showOnlySelesai -> kelasList.filter { !it.isAktif }
                else -> kelasList
            }

            return if (filteredKelas.isEmpty()) {
                ChatMessage(
                    text = when {
                        showOnlyAktif -> "Belum ada kelas aktif saat ini."
                        showOnlySelesai -> "Belum ada kelas yang sudah beres."
                        else -> "Kamu belum punya kelas yang terdaftar."
                    },
                    isUser = false,
                    quickActions = listOf("Tambah Kelas Baru" to AsistenAction.TambahKelas)
                )
            } else {
                ChatMessage(
                    text = "Berikut daftar kelasmu (${filteredKelas.size} kelas):",
                    isUser = false,
                    cards = filteredKelas.map { k ->
                        val statusLabel = if (k.isAktif) "Aktif" else "Sudah Beres"
                        val hari = dayName(k.jadwalHari)
                        val jam = if (!k.jadwalJamMulai.isNullOrBlank()) "${k.jadwalJamMulai} - ${k.jadwalJamSelesai ?: ""}" else "Jam belum diatur"
                        AsistenCardItem(
                            title = k.namaKelas,
                            subtitle = "$statusLabel • ${k.namaDosen} • $hari, $jam",
                            badge = statusLabel,
                            action = AsistenAction.BukaKelas(k.id)
                        )
                    },
                    quickActions = listOf("Tambah Kelas Baru" to AsistenAction.TambahKelas)
                )
            }
        }

        if (isKelasTarget && !isCatatanTarget && !isTugasTarget && (isEditIntent || isDeleteIntent)) {
            if (kelasList.isEmpty()) {
                return ChatMessage(
                    text = "Belum ada kelas yang bisa ${if (isDeleteIntent) "dihapus" else "diedit"}.",
                    isUser = false
                )
            }
            val matched = kelasList.filter { lower.contains(it.namaKelas.lowercase(Locale.getDefault())) }
                .ifEmpty { kelasList }

            return ChatMessage(
                text = if (isDeleteIntent) "Pilih kelas yang ingin dihapus:" else "Pilih kelas yang ingin diedit (akan membuka halaman Detail Kelas):",
                isUser = false,
                cards = matched.map { k ->
                    val statusLabel = if (k.isAktif) "Aktif" else "Sudah Beres"
                    val aksiText = if (isDeleteIntent) "Ketuk untuk konfirmasi hapus" else "Ketuk untuk buka & edit kelas"
                    AsistenCardItem(
                        title = k.namaKelas,
                        subtitle = "$statusLabel • $aksiText",
                        badge = if (isDeleteIntent) "Hapus" else "Edit",
                        action = if (isDeleteIntent) AsistenAction.HapusKelasKonfirmasi(k.id, k.namaKelas)
                        else AsistenAction.BukaKelas(k.id)
                    )
                }
            )
        }

        if (isTugasTarget && (isDoneIntent || isEditIntent || isDeleteIntent)) {
            val now = System.currentTimeMillis()
            val allTugas = dao.getTugasByUser(userId).first()
            val pool = if (isDoneIntent) allTugas.filter { !it.isSelesai } else allTugas
            if (pool.isEmpty()) {
                return ChatMessage(
                    text = if (isDoneIntent) "Semua tugasmu sudah selesai!" else "Belum ada tugas yang tersimpan.",
                    isUser = false
                )
            }
            val keyword = extractKeyword(lower)
                .replace(Regex("\\b(edit|mengedit|ubah|mengubah|ganti|hapus|menghapus|delete|bereskan|beres|selesaikan|menyelesaikan|tandai|selesai|done|kelar)\\b"), "")
                .trim()
            val matched = if (keyword.isBlank()) pool.take(10) else pool.filter {
                it.judulTugas.contains(keyword, true) ||
                        (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
            }.ifEmpty { pool.take(10) }

            val (label, badge) = when {
                isDoneIntent -> "Pilih tugas yang ingin ditandai selesai:" to "Selesaikan"
                isDeleteIntent -> "Pilih tugas yang ingin dihapus:" to "Hapus"
                else -> "Pilih tugas yang ingin diedit (akan membuka Detail Kelas):" to "Edit"
            }

            return ChatMessage(
                text = label,
                isUser = false,
                cards = matched.map { t ->
                    val statusLabel = when {
                        t.isSelesai -> "Sudah Beres"
                        t.deadlineTimestamp < now -> "Terlewat"
                        else -> "Aktif"
                    }
                    AsistenCardItem(
                        title = t.judulTugas,
                        subtitle = "$statusLabel • ${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"} • Deadline ${dateFormat.format(Date(t.deadlineTimestamp))}",
                        badge = badge,
                        action = when {
                            isDoneIntent -> AsistenAction.SelesaikanTugas(t.id, t.judulTugas)
                            isDeleteIntent -> AsistenAction.HapusTugasKonfirmasi(t.id, t.judulTugas)
                            else -> AsistenAction.BukaTugas(t.id, t.kelasId)
                        }
                    )
                }
            )
        }

        if (isCatatanTarget && (isEditIntent || isDeleteIntent || isExportIntent)) {
            val allCatatan = dao.getCatatanByUserSync(userId)
            if (allCatatan.isEmpty()) {
                return ChatMessage(text = "Belum ada catatan yang tersimpan.", isUser = false)
            }
            val keyword = extractKeyword(lower)
                .replace(Regex("\\b(edit|mengedit|ubah|mengubah|ganti|hapus|menghapus|delete|ekspor|export|cetak|print|unduh|download)\\b"), "")
                .trim()
            val matched = if (keyword.isBlank()) allCatatan.take(10) else allCatatan.filter {
                it.judulCatatan.contains(keyword, true) ||
                        it.isiCatatan.contains(keyword, true) ||
                        (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
            }.ifEmpty { allCatatan.take(10) }

            val (label, badge) = when {
                isExportIntent -> "Pilih catatan yang ingin diekspor ke PDF:" to "PDF"
                isDeleteIntent -> "Pilih catatan yang ingin dihapus:" to "Hapus"
                else -> "Pilih catatan yang ingin diedit:" to "Edit"
            }

            return ChatMessage(
                text = label,
                isUser = false,
                cards = matched.map { c ->
                    val kategori = if (c.kelasId == 0) "Catatan Umum" else (kelasMap[c.kelasId]?.namaKelas ?: "Kelas")
                    AsistenCardItem(
                        title = c.judulCatatan,
                        subtitle = "$kategori • ${c.isiCatatan.take(50)}",
                        badge = badge,
                        action = when {
                            isExportIntent -> AsistenAction.EksporCatatanPdf(c.id, c.kelasId)
                            isDeleteIntent -> AsistenAction.HapusCatatanKonfirmasi(c.id, c.judulCatatan)
                            else -> AsistenAction.EditCatatan(c.id, c.kelasId)
                        }
                    )
                }
            )
        }

        if (lower.contains("tandai") && lower.contains("baca")) {
            dao.markAllNotifikasiAsRead(userId)
            return ChatMessage(text = "Beres! Semua notifikasi sudah ditandai dibaca.", isUser = false)
        }
        if (isAddIntent && isCatatanTarget) {
            val catatanUmumKelasId = 0
            if (lower.contains("umum")) {
                return ChatMessage(
                    text = "Siap! Klik tombol di bawah untuk langsung membuat Catatan Umum.",
                    isUser = false,
                    quickActions = listOf("Buat Catatan Umum" to AsistenAction.TambahCatatan(catatanUmumKelasId))
                )
            }
            val targetKelas = kelasList.firstOrNull { lower.contains(it.namaKelas.lowercase(Locale.getDefault())) }
            if (targetKelas != null) {
                return ChatMessage(
                    text = "Siap! Klik tombol di bawah untuk langsung membuat catatan di ${targetKelas.namaKelas}.",
                    isUser = false,
                    quickActions = listOf("Buat Catatan" to AsistenAction.TambahCatatan(targetKelas.id))
                )
            }
            val cards = mutableListOf(
                AsistenCardItem(
                    title = "Catatan Umum",
                    subtitle = "Di luar kelas (seperti di menu Fokus/Pomodoro)",
                    badge = "Umum",
                    action = AsistenAction.TambahCatatan(catatanUmumKelasId)
                )
            )
            cards.addAll(
                kelasList.map { k ->
                    AsistenCardItem(
                        title = k.namaKelas,
                        subtitle = "Ketuk untuk langsung buat catatan baru",
                        badge = "Catatan",
                        action = AsistenAction.TambahCatatan(k.id)
                    )
                }
            )
            return ChatMessage(
                text = "Catatan barunya mau ditambahkan sebagai Catatan Umum atau ke kelas mana?",
                isUser = false,
                cards = cards
            )
        }
        if (isAddIntent && isTugasTarget) {
            val targetKelas = kelasList.firstOrNull { lower.contains(it.namaKelas.lowercase(Locale.getDefault())) }
            return when {
                kelasList.isEmpty() -> ChatMessage(
                    text = "Kamu belum punya kelas. Tambahkan kelas dulu sebelum membuat tugas.",
                    isUser = false,
                    quickActions = listOf("Buka Kelasku" to AsistenAction.TambahTugas(null))
                )
                targetKelas != null -> ChatMessage(
                    text = "Siap! Klik tombol di bawah untuk membuka ${targetKelas.namaKelas} dan menambahkan tugas.",
                    isUser = false,
                    quickActions = listOf("Tambah Tugas" to AsistenAction.TambahTugas(targetKelas.id))
                )
                kelasList.size == 1 -> {
                    val kelas = kelasList.first()
                    ChatMessage(
                        text = "Siap! Klik tombol di bawah untuk membuka ${kelas.namaKelas} dan menambahkan tugas.",
                        isUser = false,
                        quickActions = listOf("Tambah Tugas" to AsistenAction.TambahTugas(kelas.id))
                    )
                }
                else -> ChatMessage(
                    text = "Tugas barunya mau ditambahkan ke kelas mana?",
                    isUser = false,
                    cards = kelasList.map { k ->
                        AsistenCardItem(
                            title = k.namaKelas,
                            subtitle = "Ketuk untuk buka kelas dan tambah tugas",
                            badge = "Tugas",
                            action = AsistenAction.TambahTugas(k.id)
                        )
                    }
                )
            }
        }
        if (isAddIntent && isKelasTarget && !isCatatanTarget && !isTugasTarget) {
            return ChatMessage(
                text = "Bisa dong! Klik tombol di bawah untuk membuka menu tambah kelas.",
                isUser = false,
                quickActions = listOf("Tambah Kelas Baru" to AsistenAction.TambahKelas)
            )
        }
        if (lower.contains("mulai fokus") || lower.contains("mulai pomodoro")) {
            return ChatMessage(
                text = "Semangat belajarnya! Tekan tombol di bawah untuk membuka timer fokus.",
                isUser = false,
                quickActions = listOf("Mulai Sesi Fokus" to AsistenAction.MulaiFokus)
            )
        }

        if (lower.contains("notif") || lower.contains("belum dibaca")) {
            val unread = dao.getUnreadNotifikasiCount(userId).first()
            return if (unread == 0) {
                ChatMessage(
                    text = "Tidak ada notifikasi yang belum dibaca saat ini.",
                    isUser = false,
                    quickActions = listOf("Buka Notifikasi" to AsistenAction.BukaNotifikasi)
                )
            } else {
                ChatMessage(
                    text = "Ada $unread notifikasi yang belum dibaca.",
                    isUser = false,
                    quickActions = listOf(
                        "Buka Notifikasi" to AsistenAction.BukaNotifikasi,
                        "Tandai Semua Dibaca" to AsistenAction.TandaiSemuaNotifDibaca
                    )
                )
            }
        }

        if (lower.contains("pdf") || lower.contains("lampiran") || lower.contains("drive")) {
            val tugasWithFiles = dao.getTugasByUser(userId).first().filter {
                !it.pdfUri.isNullOrBlank() || !it.driveUrl.isNullOrBlank()
            }
            val catatanWithFiles = dao.getCatatanByUserSync(userId).filter {
                it.fileAttachments.isNotBlank()
            }
            val keyword = extractKeyword(lower)

            val filteredTugas = if (keyword.isBlank()) tugasWithFiles else tugasWithFiles.filter {
                it.judulTugas.contains(keyword, true) ||
                        (it.pdfName?.contains(keyword, true) == true) ||
                        (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
            }
            val filteredCatatan = if (keyword.isBlank()) catatanWithFiles else catatanWithFiles.filter {
                it.judulCatatan.contains(keyword, true) ||
                        it.fileAttachments.contains(keyword, true) ||
                        (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
            }

            val cards = mutableListOf<AsistenCardItem>()
            filteredTugas.forEach { t ->
                val info = buildList {
                    if (!t.pdfName.isNullOrBlank()) add("PDF: ${t.pdfName}")
                    if (!t.driveUrl.isNullOrBlank()) add("Link Drive tersedia")
                }.joinToString(" • ")
                cards.add(
                    AsistenCardItem(
                        title = t.judulTugas,
                        subtitle = "${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"} • $info",
                        badge = "Tugas",
                        action = AsistenAction.BukaTugas(t.id, t.kelasId)
                    )
                )
            }
            filteredCatatan.forEach { c ->
                val kategori = if (c.kelasId == 0) "Catatan Umum" else (kelasMap[c.kelasId]?.namaKelas ?: "Kelas")
                cards.add(
                    AsistenCardItem(
                        title = c.judulCatatan,
                        subtitle = "$kategori • Punya lampiran file",
                        badge = if (c.kelasId == 0) "Umum" else "Catatan",
                        action = AsistenAction.BukaCatatan(c.id, c.kelasId)
                    )
                )
            }

            return if (cards.isEmpty()) {
                ChatMessage(text = "Belum ditemukan tugas atau catatan yang punya lampiran PDF/Drive.", isUser = false)
            } else {
                ChatMessage(text = "Ketemu ${cards.size} item dengan lampiran:", isUser = false, cards = cards)
            }
        }

        if (lower.contains("telat") || lower.contains("terlewat") || lower.contains("overdue")) {
            val now = System.currentTimeMillis()
            val overdue = dao.getTugasByUser(userId).first().filter { !it.isSelesai && it.deadlineTimestamp < now }
            return if (overdue.isEmpty()) {
                ChatMessage(text = "Keren! Tidak ada tugas yang terlewat.", isUser = false)
            } else {
                ChatMessage(
                    text = "Ada ${overdue.size} tugas yang sudah lewat deadline:",
                    isUser = false,
                    cards = overdue.map { t ->
                        AsistenCardItem(
                            title = t.judulTugas,
                            subtitle = "${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"} • ${dateFormat.format(Date(t.deadlineTimestamp))}",
                            badge = "Terlewat",
                            action = AsistenAction.BukaTugas(t.id, t.kelasId)
                        )
                    }
                )
            }
        }

        if (lower.contains("statistik") || lower.contains("sudah selesai") || lower.contains("progres")) {
            val allTugas = dao.getTugasByUser(userId).first()
            val done = allTugas.count { it.isSelesai }
            val active = allTugas.count { !it.isSelesai }
            val overdue = allTugas.count { !it.isSelesai && it.deadlineTimestamp < System.currentTimeMillis() }
            return ChatMessage(
                text = "Statistik tugasmu saat ini:\n• Selesai: $done tugas\n• Aktif: $active tugas\n• Terlewat: $overdue tugas",
                isUser = false
            )
        }

        if (lower.contains("fokus") || lower.contains("pomodoro") || lower.contains("belajar")) {
            val sessions = dao.getFocusSessionsByUser(userId).first()
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val weekAgo = startOfToday - (6L * 24 * 60 * 60 * 1000)

            val todaySessions = sessions.filter { it.completedAt >= startOfToday }
            val weekSessions = sessions.filter { it.completedAt >= weekAgo }
            val todayMin = todaySessions.sumOf { it.durasiMenit }
            val weekMin = weekSessions.sumOf { it.durasiMenit }

            return ChatMessage(
                text = "Rekap fokus belajarmu:\n• Hari ini: ${todaySessions.size} sesi ($todayMin menit)\n• 7 hari terakhir: ${weekSessions.size} sesi ($weekMin menit)",
                isUser = false,
                quickActions = listOf("Mulai Sesi Fokus" to AsistenAction.MulaiFokus)
            )
        }

        if (lower.contains("jadwal") || lower.contains("kelas") || lower.contains("ruang")) {
            val nowCal = Calendar.getInstance()
            val todayDay = calendarDayToEntityDay(nowCal.get(Calendar.DAY_OF_WEEK))
            val tomorrowDay = if (todayDay == 7) 1 else todayDay + 1
            val currentTimeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(nowCal.time)
            val keyword = extractKeyword(lower)

            val matched = when {
                lower.contains("besok") -> kelasList.filter { it.jadwalHari == tomorrowDay }
                lower.contains("hari ini") -> kelasList.filter { it.jadwalHari == todayDay }
                lower.contains("terdekat") || lower.contains("berikutnya") || lower.contains("selanjutnya") -> {
                    kelasList
                        .filter { it.jadwalHari != null }
                        .sortedWith(
                            compareBy<KelasEntity> { k ->
                                val diffHari = (k.jadwalHari!! - todayDay + 7) % 7
                                val jamMulai = k.jadwalJamMulai
                                if (diffHari == 0 && !jamMulai.isNullOrBlank() && jamMulai < currentTimeStr) {
                                    7
                                } else {
                                    diffHari
                                }
                            }.thenBy { it.jadwalJamMulai ?: "99:99" }
                        )
                        .take(3)
                }
                keyword.isNotBlank() -> kelasList.filter {
                    it.namaKelas.contains(keyword, true) ||
                            it.namaDosen.contains(keyword, true) ||
                            (it.ruangan?.contains(keyword, true) == true)
                }
                else -> kelasList.filter { it.jadwalHari != null }.sortedBy { it.jadwalHari }
            }

            return if (matched.isEmpty()) {
                ChatMessage(text = "Jadwal kelas yang dicari tidak ditemukan.", isUser = false)
            } else {
                val cards = matched.map { k ->
                    val statusLabel = if (k.isAktif) "Aktif" else "Sudah Beres"
                    val hari = dayName(k.jadwalHari)
                    val jam = if (!k.jadwalJamMulai.isNullOrBlank()) {
                        "${k.jadwalJamMulai} - ${k.jadwalJamSelesai ?: ""}"
                    } else "Jam belum diatur"
                    val ruang = if (!k.ruangan.isNullOrBlank()) " • Ruang ${k.ruangan}" else ""
                    AsistenCardItem(
                        title = k.namaKelas,
                        subtitle = "$statusLabel • $hari, $jam$ruang",
                        badge = statusLabel,
                        action = AsistenAction.BukaKelas(k.id)
                    )
                }
                ChatMessage(text = "Ketemu ${cards.size} kelas:", isUser = false, cards = cards)
            }
        }

        if (lower.contains("tugas") || lower.contains("deadline") || lower.contains("pr")) {
            val now = System.currentTimeMillis()
            val rawTugas = dao.getTugasByUser(userId).first().sortedBy { it.deadlineTimestamp }
            val showOnlySelesai = listOf("selesai", "beres").any { lower.contains(it) }
            val showAllStatus = lower.contains("daftar") || lower.contains("semua") || lower.contains("list")

            val sourceTugas = when {
                showOnlySelesai -> rawTugas.filter { it.isSelesai }
                showAllStatus && !lower.contains("aktif") -> rawTugas
                else -> rawTugas.filter { !it.isSelesai }
            }

            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfToday = startOfToday + (24L * 60 * 60 * 1000) - 1
            val startOfTomorrow = startOfToday + (24L * 60 * 60 * 1000)
            val endOfTomorrow = startOfTomorrow + (24L * 60 * 60 * 1000) - 1

            val keyword = extractKeyword(lower)

            val matched = when {
                lower.contains("hari ini") -> sourceTugas.filter { it.deadlineTimestamp in startOfToday..endOfToday }
                lower.contains("besok") -> sourceTugas.filter { it.deadlineTimestamp in startOfTomorrow..endOfTomorrow }
                lower.contains("terdekat") || lower.contains("mendesak") -> sourceTugas.filter { !it.isSelesai && it.deadlineTimestamp >= now }.take(5)
                lower.contains("aktif") || showOnlySelesai || showAllStatus -> sourceTugas.take(15)
                keyword.isNotBlank() -> sourceTugas.filter {
                    it.judulTugas.contains(keyword, true) ||
                            it.deskripsi.contains(keyword, true) ||
                            (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
                }
                else -> sourceTugas.take(10)
            }

            return if (matched.isEmpty()) {
                ChatMessage(
                    text = when {
                        showOnlySelesai -> "Belum ada tugas yang sudah beres."
                        else -> "Tidak ada tugas aktif yang cocok."
                    },
                    isUser = false,
                    quickActions = listOf("Tambah Tugas" to AsistenAction.TambahTugas(kelasList.firstOrNull()?.id))
                )
            } else {
                ChatMessage(
                    text = "Berikut ${matched.size} tugas yang ditemukan:",
                    isUser = false,
                    cards = matched.map { t ->
                        val statusLabel = when {
                            t.isSelesai -> "Sudah Beres"
                            t.deadlineTimestamp < now -> "Terlewat"
                            else -> "Aktif"
                        }
                        AsistenCardItem(
                            title = t.judulTugas,
                            subtitle = "$statusLabel • ${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"} • Deadline ${dateFormat.format(Date(t.deadlineTimestamp))}",
                            badge = if (t.isSelesai) "Sudah Beres" else t.prioritas,
                            action = AsistenAction.BukaTugas(t.id, t.kelasId)
                        )
                    }
                )
            }
        }

        // Default: Cari Catatan
        val keyword = extractKeyword(lower)
        val allCatatan = dao.getCatatanByUserSync(userId)

        val matchedCatatan = when {
            lower.contains("umum") -> allCatatan.filter { it.kelasId == 0 }
            lower.contains("semua") || keyword.isBlank() -> allCatatan.take(10)
            else -> allCatatan.filter { c ->
                c.judulCatatan.contains(keyword, true) ||
                        c.isiCatatan.contains(keyword, true) ||
                        (kelasMap[c.kelasId]?.namaKelas?.contains(keyword, true) == true)
            }
        }

        return if (matchedCatatan.isEmpty()) {
            val isUmum = lower.contains("umum")
            ChatMessage(
                text = if (isUmum) {
                    "Belum ada Catatan Umum yang tersimpan. Yuk buat sekarang!"
                } else {
                    "Catatan tentang \"$keyword\" belum ada. Coba kata kunci lain atau buat catatan baru."
                },
                isUser = false,
                quickActions = listOf(
                    if (isUmum) "Buat Catatan Umum" to AsistenAction.TambahCatatan(0)
                    else "Buat Catatan Baru" to AsistenAction.TambahCatatan(0)
                )
            )
        } else {
            val label = when {
                lower.contains("umum") -> "Catatan Umum"
                keyword.isBlank() -> "catatan terbarumu"
                else -> "catatan tentang \"$keyword\""
            }
            ChatMessage(
                text = "Ketemu ${matchedCatatan.size} $label:",
                isUser = false,
                cards = matchedCatatan.map { c ->
                    val kategori = if (c.kelasId == 0) "Catatan Umum" else (kelasMap[c.kelasId]?.namaKelas ?: "Kelas")
                    AsistenCardItem(
                        title = c.judulCatatan,
                        subtitle = "$kategori • ${c.isiCatatan.take(60)}",
                        badge = if (c.kelasId == 0) "Umum" else "Catatan",
                        action = AsistenAction.BukaCatatan(c.id, c.kelasId)
                    )
                },
                quickActions = listOf("Buat Catatan Umum" to AsistenAction.TambahCatatan(0))
            )
        }
    }

    private fun extractKeyword(lowerInput: String): String {
        return lowerInput
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in stopWords }
            .joinToString(" ")
    }

    private fun formatKategoriLabel(kategori: String): String {
        return if (kategori.equals("PRIBADI", ignoreCase = true)) "(pribadi)" else kategori.uppercase()
    }

    private fun formatHariRutinan(hariCsv: String): String {
        val map = mapOf(
            Calendar.MONDAY to "Sen",
            Calendar.TUESDAY to "Sel",
            Calendar.WEDNESDAY to "Rab",
            Calendar.THURSDAY to "Kam",
            Calendar.FRIDAY to "Jum",
            Calendar.SATURDAY to "Sab",
            Calendar.SUNDAY to "Min"
        )
        val names = hariCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .mapNotNull { map[it] }
        return if (names.isEmpty()) "-" else names.joinToString(", ")
    }

    private fun calendarDayToEntityDay(calendarDay: Int): Int {
        return if (calendarDay == Calendar.SUNDAY) 7 else calendarDay - 1
    }

    private fun dayName(day: Int?): String = when (day) {
        1 -> "Senin"
        2 -> "Selasa"
        3 -> "Rabu"
        4 -> "Kamis"
        5 -> "Jumat"
        6 -> "Sabtu"
        7 -> "Minggu"
        else -> "Belum dijadwalkan"
    }
}