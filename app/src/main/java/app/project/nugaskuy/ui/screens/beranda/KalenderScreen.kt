package app.project.nugaskuy.ui.screens.beranda

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.ui.components.KelasColorOption
import app.project.nugaskuy.ui.components.KelasLogoBox
import app.project.nugaskuy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

private val KALENDER_HARI_OPTIONS = listOf(
    Calendar.MONDAY to "Sen",
    Calendar.TUESDAY to "Sel",
    Calendar.WEDNESDAY to "Rab",
    Calendar.THURSDAY to "Kam",
    Calendar.FRIDAY to "Jum",
    Calendar.SATURDAY to "Sab",
    Calendar.SUNDAY to "Min"
)

private data class KalenderDayCell(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val dayOfWeek: Int,
    val dayOfYear: Int,
    val isCurrentMonth: Boolean,
    val timeInMillis: Long
)

private sealed class KalenderDayEntry(val sortMinutes: Int, val key: String) {
    data class Kelas(val kelas: KelasEntity, val jamLabel: String, val minutes: Int) :
        KalenderDayEntry(minutes, "k_${kelas.id}")

    data class Agenda(val agenda: AgendaEntity, val jamLabel: String, val minutes: Int) :
        KalenderDayEntry(minutes, "a_${agenda.id}")

    data class Tugas(val tugasUi: DeadlineTugasUiModel, val jamLabel: String, val minutes: Int) :
        KalenderDayEntry(minutes, "t_${tugasUi.tugas.id}")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KalenderScreen(
    onBack: () -> Unit,
    onNavigateToDetailKelas: (Int) -> Unit,
    viewModel: BerandaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }

    var selectedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }

    var showAgendaDialog by remember { mutableStateOf(false) }
    var agendaToEdit by remember { mutableStateOf<AgendaEntity?>(null) }

    val localeId = remember { Locale("id", "ID") }
    val monthTitleFmt = remember { SimpleDateFormat("MMMM yyyy", localeId) }
    val shortMonthYearFmt = remember { SimpleDateFormat("MMM yyyy", localeId) }
    val dayNameFmt = remember { SimpleDateFormat("EEEE", localeId) }
    val jamFmt = remember { SimpleDateFormat("HH.mm", localeId) }

    val displayedMonthText = remember(displayedYear, displayedMonth) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        monthTitleFmt.format(c.time).replaceFirstChar { it.uppercase() }
    }

    val selectedCal = remember(selectedYear, selectedMonth, selectedDay) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, selectedDay)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    val calendarCells = remember(displayedYear, displayedMonth) {
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6 (Minggu=0)
        val startCal = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -offset)
        }
        (0 until 42).map { i ->
            val c = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            KalenderDayCell(
                year = c.get(Calendar.YEAR),
                month = c.get(Calendar.MONTH),
                dayOfMonth = c.get(Calendar.DAY_OF_MONTH),
                dayOfWeek = c.get(Calendar.DAY_OF_WEEK),
                dayOfYear = c.get(Calendar.DAY_OF_YEAR),
                isCurrentMonth = c.get(Calendar.MONTH) == displayedMonth &&
                        c.get(Calendar.YEAR) == displayedYear,
                timeInMillis = c.timeInMillis
            )
        }
    }

    fun getEntriesForDay(year: Int, dayOfYear: Int, dayOfWeek: Int): List<KalenderDayEntry> {
        val kelasHari = (dayOfWeek + 5) % 7 + 1 // 1=Senin..7=Minggu
        val list = mutableListOf<KalenderDayEntry>()

        state.daftarKelas
            .map { it.kelas }
            .filter { it.isAktif && it.jadwalHari == kelasHari }
            .forEach { kelas ->
                val jamMulai = kelas.jadwalJamMulai?.replace(":", ".") ?: "00.00"
                val parts = jamMulai.split(".")
                val min = (parts.getOrNull(0)?.toIntOrNull() ?: 0) * 60 +
                        (parts.getOrNull(1)?.toIntOrNull() ?: 0)
                list.add(KalenderDayEntry.Kelas(kelas, jamMulai, min))
            }

        state.agendaList.filter { item ->
            if (item.isRutinan) {
                item.hariRutinan.split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .contains(dayOfWeek)
            } else {
                val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
                c.get(Calendar.YEAR) == year && c.get(Calendar.DAY_OF_YEAR) == dayOfYear
            }
        }.forEach { item ->
            val c = Calendar.getInstance().apply { timeInMillis = item.tanggalTimestamp }
            val min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            list.add(KalenderDayEntry.Agenda(item, jamFmt.format(c.time), min))
        }

        state.deadlineMendesak.filter { dm ->
            val c = Calendar.getInstance().apply { timeInMillis = dm.tugas.deadlineTimestamp }
            c.get(Calendar.YEAR) == year && c.get(Calendar.DAY_OF_YEAR) == dayOfYear
        }.forEach { dm ->
            val c = Calendar.getInstance().apply { timeInMillis = dm.tugas.deadlineTimestamp }
            val min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            list.add(KalenderDayEntry.Tugas(dm, jamFmt.format(c.time), min))
        }

        return list.sortedBy { it.sortMinutes }
    }

    val selectedEntries = remember(
        selectedYear, selectedMonth, selectedDay,
        state.daftarKelas, state.agendaList, state.deadlineMendesak
    ) {
        getEntriesForDay(
            year = selectedCal.get(Calendar.YEAR),
            dayOfYear = selectedCal.get(Calendar.DAY_OF_YEAR),
            dayOfWeek = selectedCal.get(Calendar.DAY_OF_WEEK)
        )
    }

    val countKelas = selectedEntries.count { it is KalenderDayEntry.Kelas }
    val countAgenda = selectedEntries.count { it is KalenderDayEntry.Agenda }
    val countTugas = selectedEntries.count { it is KalenderDayEntry.Tugas }

    val summaryBadgeText = remember(countKelas, countAgenda, countTugas) {
        val parts = mutableListOf<String>()
        if (countKelas > 0) parts.add("$countKelas Kelas")
        if (countAgenda > 0) parts.add("$countAgenda Agenda")
        if (countTugas > 0) parts.add("$countTugas Tugas")
        if (parts.isEmpty()) "Hari Kosong" else parts.joinToString(" • ")
    }

    if (showAgendaDialog) {
        KalenderAgendaDialog(
            existing = agendaToEdit,
            defaultDateMillis = selectedCal.timeInMillis,
            onDismiss = {
                showAgendaDialog = false
                agendaToEdit = null
            },
            onSave = { judul, kategori, tanggalMillis, catatan, isRutinan, hariRutinan ->
                val target = agendaToEdit
                if (target == null) {
                    viewModel.tambahAgenda(judul, kategori, tanggalMillis, catatan, isRutinan, hariRutinan)
                } else {
                    viewModel.editAgenda(target, judul, kategori, tanggalMillis, catatan, isRutinan, hariRutinan)
                }
                showAgendaDialog = false
                agendaToEdit = null
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Kalender",
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val now = Calendar.getInstance()
                            displayedYear = now.get(Calendar.YEAR)
                            displayedMonth = now.get(Calendar.MONTH)
                            selectedYear = now.get(Calendar.YEAR)
                            selectedMonth = now.get(Calendar.MONTH)
                            selectedDay = now.get(Calendar.DAY_OF_MONTH)
                        }
                    ) {
                        Text("Hari Ini", fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. NAVIGASI BULAN
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Bulan Sebelumnya",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = displayedMonthText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    IconButton(
                        onClick = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Bulan Berikutnya",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. HEADER HARI + GRID TANGGAL
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val dayHeaders = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEachIndexed { idx, name ->
                            val isWeekend = idx == 0 || idx == 6
                            Text(
                                text = name,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isWeekend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    calendarCells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            week.forEach { cell ->
                                val isSelected = cell.year == selectedYear &&
                                        cell.month == selectedMonth &&
                                        cell.dayOfMonth == selectedDay
                                val isToday = cell.year == todayYear &&
                                        cell.dayOfYear == todayDayOfYear
                                val isWeekend = cell.dayOfWeek == Calendar.SUNDAY ||
                                        cell.dayOfWeek == Calendar.SATURDAY

                                val dayEntries = remember(
                                    cell, state.daftarKelas, state.agendaList, state.deadlineMendesak
                                ) {
                                    getEntriesForDay(cell.year, cell.dayOfYear, cell.dayOfWeek)
                                }
                                val hasKelas = dayEntries.any { it is KalenderDayEntry.Kelas }
                                val hasAgenda = dayEntries.any { it is KalenderDayEntry.Agenda }
                                val hasTugas = dayEntries.any { it is KalenderDayEntry.Tugas }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedYear = cell.year
                                            selectedMonth = cell.month
                                            selectedDay = cell.dayOfMonth
                                            if (!cell.isCurrentMonth) {
                                                displayedYear = cell.year
                                                displayedMonth = cell.month
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                else Color.Transparent
                                            )
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        1.5.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        CircleShape
                                                    )
                                                } else if (isToday) {
                                                    Modifier.border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                        CircleShape
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold
                                            else FontWeight.Medium,
                                            color = when {
                                                !cell.isCurrentMonth ->
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                isSelected || isToday ->
                                                    MaterialTheme.colorScheme.primary
                                                isWeekend ->
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                                else ->
                                                    MaterialTheme.colorScheme.onBackground
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.height(5.dp)
                                    ) {
                                        if (hasKelas) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(LabelBlue)
                                            )
                                        }
                                        if (hasAgenda) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(LabelGreen)
                                            )
                                        }
                                        if (hasTugas) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(LabelRed)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Legenda titik warna
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = LabelBlue, label = "Kelas")
                        Spacer(modifier = Modifier.width(14.dp))
                        LegendDot(color = LabelGreen, label = "Agenda")
                        Spacer(modifier = Modifier.width(14.dp))
                        LegendDot(color = LabelRed, label = "Tugas")
                    }
                }
            }

            // 3. KARTU RINGKASAN TANGGAL TERPILIH
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedDay.toString(),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${dayNameFmt.format(selectedCal.time).replaceFirstChar { it.uppercase() }}, ${shortMonthYearFmt.format(selectedCal.time)}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = summaryBadgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            TextButton(
                                onClick = {
                                    agendaToEdit = null
                                    showAgendaDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah Agenda", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 4. DAFTAR KEGIATAN / EMPTY STATE
            if (selectedEntries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Belum ada kegiatan di tanggal ini",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tambahkan agenda atau pengingat langsung untuk tanggal ini.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = {
                                agendaToEdit = null
                                showAgendaDialog = true
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Agenda", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                items(selectedEntries, key = { it.key }) { entry ->
                    when (entry) {
                        is KalenderDayEntry.Kelas -> {
                            val kelas = entry.kelas
                            val sub = buildString {
                                append(entry.jamLabel)
                                if (!kelas.jadwalJamSelesai.isNullOrBlank()) {
                                    append("–${kelas.jadwalJamSelesai.replace(":", ".")}")
                                }
                                if (!kelas.ruangan.isNullOrBlank()) {
                                    append(" • ${kelas.ruangan}")
                                } else {
                                    append(" • ${kelas.namaDosen}")
                                }
                            }
                            Surface(
                                onClick = { onNavigateToDetailKelas(kelas.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.jamLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    KelasLogoBox(
                                        iconName = kelas.iconName,
                                        logoUri = kelas.logoUri,
                                        warnaLabel = kelas.warnaLabel,
                                        isDark = state.isDarkMode,
                                        boxSize = 36.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = kelas.namaKelas,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sub,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        is KalenderDayEntry.Agenda -> {
                            val ag = entry.agenda
                            val katLabel = if (ag.kategori.equals("PRIBADI", true)) "(pribadi)" else ag.kategori
                            val sub = buildString {
                                if (ag.isRutinan) append("Rutinan • ")
                                append(katLabel)
                                if (ag.catatan.isNotBlank()) append(" • ${ag.catatan}")
                            }
                            Surface(
                                onClick = {
                                    agendaToEdit = ag
                                    showAgendaDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.jamLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Checkbox(
                                        checked = ag.isSelesai,
                                        onCheckedChange = { viewModel.toggleAgendaSelesai(ag) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ag.judul,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = if (ag.isSelesai) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (ag.isSelesai) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sub,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.hapusAgenda(ag) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        is KalenderDayEntry.Tugas -> {
                            val dm = entry.tugasUi
                            Surface(
                                onClick = { onNavigateToDetailKelas(dm.tugas.kelasId) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.jamLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LabelRed,
                                        modifier = Modifier.width(46.dp)
                                    )
                                    Checkbox(
                                        checked = dm.tugas.isSelesai,
                                        onCheckedChange = { viewModel.toggleTugasSelesai(dm.tugas) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dm.tugas.judulTugas,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Deadline • ${dm.namaKelas}",
                                            fontSize = 11.5.sp,
                                            color = LabelRed,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KalenderAgendaDialog(
    existing: AgendaEntity?,
    defaultDateMillis: Long,
    onDismiss: () -> Unit,
    onSave: (
        judul: String,
        kategori: String,
        tanggalMillis: Long,
        catatan: String,
        isRutinan: Boolean,
        hariRutinan: String
    ) -> Unit
) {
    val isEdit = existing != null
    var judul by remember { mutableStateOf(existing?.judul ?: "") }
    var kategori by remember { mutableStateOf(existing?.kategori ?: "PRIBADI") }
    var catatan by remember { mutableStateOf(existing?.catatan ?: "") }
    var isRutinan by remember { mutableStateOf(existing?.isRutinan ?: false) }
    var selectedHari by remember {
        mutableStateOf(
            existing?.hariRutinan
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: setOf(Calendar.getInstance().apply { timeInMillis = defaultDateMillis }.get(Calendar.DAY_OF_WEEK))
        )
    }
    var selectedTanggalMillis by remember {
        mutableLongStateOf(existing?.tanggalTimestamp ?: defaultDateMillis)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateShortFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }
    val timeFmt = remember { SimpleDateFormat("HH.mm", Locale("id", "ID")) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedTanggalMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedUtc
                        }
                        val localCal = Calendar.getInstance().apply {
                            timeInMillis = selectedTanggalMillis
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }
                        selectedTanggalMillis = localCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = Calendar.getInstance().apply { timeInMillis = selectedTanggalMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Agenda", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = selectedTanggalMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                    }
                    selectedTanggalMillis = updated.timeInMillis
                    showTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEdit) "Edit Agenda" else "Tambah Agenda Baru", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Agenda") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("UH" to "UH", "UTS" to "UTS", "UAS" to "UAS", "PRIBADI" to "(pribadi)").forEach { (key, lbl) ->
                        FilterChip(
                            selected = kategori == key,
                            onClick = { kategori = key },
                            label = { Text(lbl, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rutinan Mingguan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Otomatis berulang di hari yang dipilih",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = isRutinan, onCheckedChange = { isRutinan = it })
                    }
                }

                if (isRutinan) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KALENDER_HARI_OPTIONS.forEach { (dayConst, label) ->
                            val selected = selectedHari.contains(dayConst)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedHari = if (selected) {
                                        if (selectedHari.size > 1) selectedHari - dayConst else selectedHari
                                    } else {
                                        selectedHari + dayConst
                                    }
                                },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(dateShortFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(timeFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan / Materi (Opsional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hariCsv = selectedHari.sorted().joinToString(",")
                    onSave(judul, kategori, selectedTanggalMillis, catatan, isRutinan, hariCsv)
                },
                enabled = judul.isNotBlank() && (!isRutinan || selectedHari.isNotEmpty())
            ) {
                Text(if (isEdit) "Simpan" else "Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}