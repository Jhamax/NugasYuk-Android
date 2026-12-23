package app.project.nugaskuy.ui.asisten

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.preferences.SessionManager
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

@HiltViewModel
class AsistenViewModel @Inject constructor(
    private val dao: ProduktifDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Halo! Aku Asisten NugasYuk! Mau cari catatan, cek tugas, jadwal kelas, atau rekap fokus hari ini?",
                isUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _pendingNavAction = MutableStateFlow<AsistenAction?>(null)
    val pendingNavAction: StateFlow<AsistenAction?> = _pendingNavAction.asStateFlow()

    private val dateFormat = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID"))

    private val stopWords = setOf(
        "dimana", "di", "mana", "sih", "saya", "aku", "mau", "mencari", "cari",
        "carikan", "tolong", "ada", "gak", "nggak", "tidak", "yang", "dong",
        "deh", "ya", "kah", "apa", "saja", "lihat", "tampilkan",
        "cek", "info", "tentang", "soal", "materi", "catatan", "tugas", "kelas",
        "jadwal", "pr", "aja", "lagi", "ini", "itu", "file", "pdf",
        "link", "drive", "lampiran", "ruang", "besok", "hari", "terdekat"
    )

    fun clearPendingAction() {
        _pendingNavAction.value = null
    }

    fun executeAction(action: AsistenAction) {
        if (action is AsistenAction.TandaiSemuaNotifDibaca) {
            markAllNotificationsRead()
        } else {
            _pendingNavAction.value = action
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

    private fun appendMessage(msg: ChatMessage) {
        _messages.update { it + msg }
    }

    private suspend fun processQuery(input: String, userId: Int): ChatMessage {
        val lower = input.lowercase(Locale.getDefault())
        val kelasList = dao.getKelasByUserSync(userId)
        val kelasMap = kelasList.associateBy { it.id }

        // 1. Perintah Aksi Cepat (Shortcut)
        if (lower.contains("buat kelas") || lower.contains("tambah kelas")) {
            return ChatMessage(
                text = "Bisa dong! Klik tombol di bawah untuk membuka menu tambah kelas.",
                isUser = false,
                quickActions = listOf("Tambah Kelas Baru" to AsistenAction.TambahKelas)
            )
        }
        if (lower.contains("tandai") && lower.contains("baca")) {
            dao.markAllNotifikasiAsRead(userId)
            return ChatMessage(text = "Beres! Semua notifikasi sudah ditandai dibaca.", isUser = false)
        }
        if (lower.contains("buat catatan") || lower.contains("tambah catatan")) {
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
        if (lower.contains("buat tugas") || lower.contains("tambah tugas")) {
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
        if (lower.contains("mulai fokus") || lower.contains("mulai pomodoro")) {
            return ChatMessage(
                text = "Semangat belajarnya! Tekan tombol di bawah untuk membuka timer fokus.",
                isUser = false,
                quickActions = listOf("Mulai Sesi Fokus" to AsistenAction.MulaiFokus)
            )
        }

        // 2. Cek Notifikasi Belum Dibaca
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

        // 3. Cari Lampiran PDF / Link Drive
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

        // 4. Statistik & Tugas Terlewat (Overdue)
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

        // 5. Rekap Sesi Fokus (Pomodoro)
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

        // 6. Cek Jadwal Kelas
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
                            compareBy<app.project.nugaskuy.data.local.entity.KelasEntity> { k ->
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
                    val hari = dayName(k.jadwalHari)
                    val jam = if (!k.jadwalJamMulai.isNullOrBlank()) {
                        "${k.jadwalJamMulai} - ${k.jadwalJamSelesai ?: ""}"
                    } else "Jam belum diatur"
                    val ruang = if (!k.ruangan.isNullOrBlank()) " • Ruang ${k.ruangan}" else ""
                    AsistenCardItem(
                        title = k.namaKelas,
                        subtitle = "$hari, $jam$ruang",
                        badge = "Kelas",
                        action = AsistenAction.BukaKelas(k.id)
                    )
                }
                ChatMessage(text = "Ketemu ${cards.size} kelas:", isUser = false, cards = cards)
            }
        }

        // 7. Cek Tugas Cepat
        if (lower.contains("tugas") || lower.contains("deadline") || lower.contains("pr")) {
            val now = System.currentTimeMillis()
            val allTugas = dao.getTugasByUser(userId).first()
                .filter { !it.isSelesai }
                .sortedBy { it.deadlineTimestamp }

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
                lower.contains("hari ini") -> allTugas.filter { it.deadlineTimestamp in startOfToday..endOfToday }
                lower.contains("besok") -> allTugas.filter { it.deadlineTimestamp in startOfTomorrow..endOfTomorrow }
                lower.contains("terdekat") || lower.contains("mendesak") -> allTugas.filter { it.deadlineTimestamp >= now }.take(5)
                keyword.isNotBlank() -> allTugas.filter {
                    it.judulTugas.contains(keyword, true) ||
                            it.deskripsi.contains(keyword, true) ||
                            (kelasMap[it.kelasId]?.namaKelas?.contains(keyword, true) == true)
                }
                else -> allTugas.take(5)
            }

            return if (matched.isEmpty()) {
                ChatMessage(
                    text = "Tidak ada tugas aktif yang cocok.",
                    isUser = false,
                    quickActions = listOf("Tambah Tugas" to AsistenAction.TambahTugas(kelasList.firstOrNull()?.id))
                )
            } else {
                ChatMessage(
                    text = "Berikut ${matched.size} tugas aktif yang ditemukan:",
                    isUser = false,
                    cards = matched.map { t ->
                        AsistenCardItem(
                            title = t.judulTugas,
                            subtitle = "${kelasMap[t.kelasId]?.namaKelas ?: "Kelas"} • Deadline ${dateFormat.format(Date(t.deadlineTimestamp))}",
                            badge = t.prioritas,
                            action = AsistenAction.BukaTugas(t.id, t.kelasId)
                        )
                    }
                )
            }
        }

        // 8. Cari Catatan (default / fallback)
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