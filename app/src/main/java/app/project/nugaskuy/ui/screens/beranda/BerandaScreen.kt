package app.project.nugaskuy.ui.screens.beranda

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.ui.components.KelasColorOption
import app.project.nugaskuy.ui.components.KelasLogoBox
import app.project.nugaskuy.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

private val HARI_OPTIONS = listOf(
    Calendar.MONDAY to "Sen",
    Calendar.TUESDAY to "Sel",
    Calendar.WEDNESDAY to "Rab",
    Calendar.THURSDAY to "Kam",
    Calendar.FRIDAY to "Jum",
    Calendar.SATURDAY to "Sab",
    Calendar.SUNDAY to "Min"
)

private fun formatHariRutinan(hariCsv: String): String {
    val map = HARI_OPTIONS.toMap()
    val names = hariCsv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .mapNotNull { map[it] }
    return if (names.isEmpty()) "-" else names.joinToString(", ")
}

@Composable
fun BerandaScreen(
    onNavigateToFokus: () -> Unit,
    onNavigateToKelasku: () -> Unit,
    onTambahKelas: () -> Unit,
    onNavigateToDetailKelas: (Int) -> Unit,
    onOpenNotifikasi: () -> Unit,
    onOpenKalender: () -> Unit,
    viewModel: BerandaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAgendaDialog by remember { mutableStateOf(false) }
    var agendaToEdit by remember { mutableStateOf<AgendaEntity?>(null) }
    var agendaFilter by remember { mutableStateOf("SEMUA") }

    val filteredAgenda = remember(state.agendaList, agendaFilter) {
        when (agendaFilter) {
            "SEMUA" -> state.agendaList
            "RUTINAN" -> state.agendaList.filter { it.isRutinan }
            else -> state.agendaList.filter { it.kategori.equals(agendaFilter, ignoreCase = true) }
        }
    }

    if (showAgendaDialog) {
        AgendaFormDialog(
            existing = agendaToEdit,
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. HEADER & TOMBOL GANTI TEMA & NOTIFIKASI
        item {
            HeaderSection(
                namaUser = state.namaUser,
                fotoUri = state.fotoUri,
                isDarkMode = state.isDarkMode,
                unreadNotifCount = state.unreadNotifCount,
                onToggleTheme = { viewModel.toggleDarkMode() },
                onOpenNotifikasi = onOpenNotifikasi
            )
        }

        // 2. QUICK ACTION (Mulai Fokus & Tambah Kelas)
        item {
            QuickActionSection(
                onMulaiFokus = onNavigateToFokus,
                onTambahKelas = onTambahKelas
            )
        }

        // 3. MINI CALENDAR (Minggu Ini)
        item {
            MiniCalendarSection(
                tugasList = state.deadlineMendesak,
                onClick = onOpenKalender
            )
        }

        // 3b. TIMELINE JADWAL HARI INI (Kelas + Agenda/Rutinan + Deadline Tugas)
        item {
            JadwalHariIniTimelineSection(
                items = state.jadwalHariIni,
                isDark = state.isDarkMode,
                onItemClick = { item ->
                    item.kelasId?.let { onNavigateToDetailKelas(it) }
                },
                onTambahAgenda = {
                    agendaToEdit = null
                    showAgendaDialog = true
                }
            )
        }

        // 4. PRODUCTIVITY STATS
        item {
            ProductivityStatsSection(
                streakHari = state.streakHari,
                selesai = state.tugasSelesaiCount,
                total = state.totalTugasCount
            )
        }

        // 5. DAFTAR KELASKU
        item {
            DaftarKelaskuSection(
                daftarKelas = state.daftarKelas,
                isDark = state.isDarkMode,
                onLihatSemua = onNavigateToKelasku,
                onTambahKelas = onTambahKelas
            )
        }

        // 6. DEADLINE MENDESAK
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Deadline Mendesak",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.deadlineMendesak.size} tugas",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.deadlineMendesak.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.TaskAlt,
                    title = "Belum ada deadline mendesak",
                    subtitle = "Semua tugas aman terkendali atau belum ada tugas ditambahkan."
                )
            }
        } else {
            items(state.deadlineMendesak, key = { "tugas_${it.tugas.id}" }) { item ->
                DeadlineItemCard(
                    item = item,
                    isDark = state.isDarkMode,
                    onCardClick = { onNavigateToDetailKelas(item.tugas.kelasId) },
                    onCheckedChange = { viewModel.toggleTugasSelesai(item.tugas) }
                )
            }
        }

        // 7. AGENDA & PENGINGAT (Rutinan, UH, UTS, UAS, (pribadi))
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Agenda & Pengingat",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Rutinan mingguan, UH, UTS, UAS & (pribadi)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            agendaToEdit = null
                            showAgendaDialog = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Filter kategori agenda
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "SEMUA" to "Semua",
                        "RUTINAN" to "Rutinan",
                        "UH" to "UH",
                        "UTS" to "UTS",
                        "UAS" to "UAS",
                        "PRIBADI" to "(pribadi)"
                    ).forEach { (key, label) ->
                        val selected = agendaFilter == key
                        FilterChip(
                            selected = selected,
                            onClick = { agendaFilter = key },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        if (filteredAgenda.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.EventNote,
                    title = "Belum ada agenda",
                    subtitle = "Ketuk '+ Tambah' untuk mencatat rutinan mingguan, UH, UTS, UAS, atau pengingat (pribadi).",
                    onClick = {
                        agendaToEdit = null
                        showAgendaDialog = true
                    }
                )
            }
        } else {
            items(filteredAgenda, key = { "agenda_${it.id}" }) { agenda ->
                AgendaItemCard(
                    agenda = agenda,
                    isDark = state.isDarkMode,
                    onToggle = { viewModel.toggleAgendaSelesai(agenda) },
                    onEdit = {
                        agendaToEdit = agenda
                        showAgendaDialog = true
                    },
                    onDelete = { viewModel.hapusAgenda(agenda) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeaderSection(
    namaUser: String,
    fotoUri: String?,
    isDarkMode: Boolean,
    unreadNotifCount: Int,
    onToggleTheme: () -> Unit,
    onOpenNotifikasi: () -> Unit
) {
    val profileBitmap = remember(fotoUri) {
        if (!fotoUri.isNullOrBlank()) {
            val file = File(fotoUri)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else null
        } else null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (profileBitmap != null) {
                    Image(
                        bitmap = profileBitmap,
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = namaUser.take(1).uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "NugasYuk!",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Halo, $namaUser!",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Siap produktif hari ini?",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Ganti Tema",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(
                    onClick = onOpenNotifikasi,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifikasi",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (unreadNotifCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(LabelRed)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionSection(
    onMulaiFokus: () -> Unit,
    onTambahKelas: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Quick Action",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onMulaiFokus,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Mulai Fokus",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "(Pomodoro)",
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Surface(
                onClick = onTambahKelas,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddBox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tambah Kelas",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCalendarSection(
    tugasList: List<DeadlineTugasUiModel>,
    onClick: () -> Unit
) {
    val calendar = remember { Calendar.getInstance() }
    val todayDayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
    val monthYearText = remember {
        SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(calendar.time)
    }

    val weekDays = remember {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        (0..6).map { offset ->
            val dayCal = cal.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_MONTH, offset)
            dayCal
        }
    }

    val dayNames = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mini Calendar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = monthYearText,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                weekDays.forEachIndexed { index, dayCal ->
                    val isToday = dayCal.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
                    val hasDeadline = tugasList.any { item ->
                        val tCal = Calendar.getInstance().apply { timeInMillis = item.tugas.deadlineTimestamp }
                        tCal.get(Calendar.DAY_OF_YEAR) == dayCal.get(Calendar.DAY_OF_YEAR)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                    ) {
                        Text(
                            text = dayNames[index],
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = if (isToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dayCal.get(Calendar.DAY_OF_MONTH).toString(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasDeadline) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JadwalHariIniTimelineSection(
    items: List<JadwalTimelineItem>,
    isDark: Boolean,
    onItemClick: (JadwalTimelineItem) -> Unit,
    onTambahAgenda: () -> Unit
) {
    val todayLabel = remember {
        SimpleDateFormat("EEEE, dd MMM", Locale("id", "ID")).format(Date())
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Jadwal Hari Ini",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = todayLabel,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.EventAvailable,
                title = "Belum ada jadwal hari ini",
                subtitle = "Kelas, aktivitas/rutinan, dan deadline tugas hari ini akan muncul berurutan di sini.",
                onClick = onTambahAgenda
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    val (icon, accentColor, bgColor) = when (item.tipe) {
                        TimelineTipe.KELAS -> {
                            val (ac, bg) = KelasColorOption.getStyle(item.warnaLabel, isDark)
                            Triple(Icons.Outlined.School, ac, bg)
                        }
                        TimelineTipe.AGENDA -> Triple(
                            Icons.Outlined.EventNote,
                            LabelGreen,
                            if (isDark) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg
                        )
                        TimelineTipe.TUGAS -> Triple(
                            Icons.Rounded.PriorityHigh,
                            LabelRed,
                            if (isDark) LabelRed.copy(alpha = 0.22f) else LabelRedBg
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.jamLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(48.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = { onItemClick(item) },
                            enabled = item.kelasId != null,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.tipe == TimelineTipe.KELAS) {
                                    KelasLogoBox(
                                        iconName = item.iconName,
                                        logoUri = item.logoUri,
                                        warnaLabel = item.warnaLabel,
                                        isDark = isDark,
                                        boxSize = 36.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 10.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.judul,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (item.isSelesai) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (item.isSelesai) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.subjudul,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    }
}

@Composable
private fun ProductivityStatsSection(
    streakHari: Int,
    selesai: Int,
    total: Int
) {
    val progress = if (total == 0) 0f else selesai.toFloat() / total.toFloat()
    val motivationText = when {
        total == 0 -> "Yuk mulai tambahkan kelas & tugas pertamamu!"
        selesai == total -> "Luar biasa! Semua tugasmu hari ini tuntas!"
        else -> "Sedikit lagi, kamu pasti bisa!"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Productivity Stats",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    CircularProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        strokeWidth = 6.dp
                    )
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 6.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(18.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Streak: $streakHari Hari",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (total == 0) "Belum ada tugas tercatat"
                        else "Tugas Selesai: $selesai/$total Selesai",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = motivationText,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DaftarKelaskuSection(
    daftarKelas: List<KelasWithProgress>,
    isDark: Boolean,
    onLihatSemua: () -> Unit,
    onTambahKelas: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (daftarKelas.isEmpty()) onTambahKelas() else onLihatSemua()
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daftar Kelasku",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Lihat Semua Kelas",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (daftarKelas.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.School,
                title = "Belum ada mata kuliah",
                subtitle = "Ketuk di sini atau tekan 'Tambah Kelas' untuk mulai mengatur jadwal & tugas kuliah.",
                onClick = onTambahKelas
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(daftarKelas, key = { it.kelas.id }) { item ->
                    KelasHomeCard(item = item, isDark = isDark, onClick = onLihatSemua)
                }
            }
        }
    }
}

@Composable
private fun KelasHomeCard(
    item: KelasWithProgress,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val (accentColor, _) = KelasColorOption.getStyle(item.kelas.warnaLabel, isDark)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.width(185.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            KelasLogoBox(
                iconName = item.kelas.iconName,
                logoUri = item.kelas.logoUri,
                warnaLabel = item.kelas.warnaLabel,
                isDark = isDark,
                boxSize = 38.dp,
                iconSize = 20.dp,
                cornerRadius = 10.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = item.kelas.namaKelas,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "${item.progressPercent}% Tuntas",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { item.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = item.kelas.semester,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Dosen: ${item.kelas.namaDosen}",
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeadlineItemCard(
    item: DeadlineTugasUiModel,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val tugas = item.tugas
    val diffMillis = tugas.deadlineTimestamp - System.currentTimeMillis()
    val diffDays = TimeUnit.MILLISECONDS.toDays(diffMillis)
    val isUrgent = diffDays <= 1 || tugas.prioritas == "HIGH"

    val statusText = when {
        diffDays < 0 -> "Terlewat"
        diffDays == 0L -> "Hari Ini"
        else -> "Tenggat: H-$diffDays"
    }

    val badgeColor = if (isUrgent) LabelRed else LabelYellow
    val badgeBg = if (isUrgent) {
        if (isDark) LabelRed.copy(alpha = 0.22f) else LabelRedBg
    } else {
        if (isDark) LabelYellow.copy(alpha = 0.22f) else LabelYellowBg
    }

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PriorityHigh,
                    contentDescription = null,
                    tint = badgeColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tugas.judulTugas,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.namaKelas,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeColor
                )
            }

            Checkbox(
                checked = tugas.isSelesai,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun AgendaItemCard(
    agenda: AgendaEntity,
    isDark: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")) }
    val timeFmt = remember { SimpleDateFormat("HH.mm", Locale("id", "ID")) }

    val (badgeColor, badgeBg) = when (agenda.kategori.uppercase()) {
        "UAS" -> LabelRed to (if (isDark) LabelRed.copy(alpha = 0.22f) else LabelRedBg)
        "UTS" -> LabelYellow to (if (isDark) LabelYellow.copy(alpha = 0.22f) else LabelYellowBg)
        "UH" -> LabelBlue to (if (isDark) LabelBlue.copy(alpha = 0.22f) else LabelBlueBg)
        else -> LabelGreen to (if (isDark) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg)
    }

    val jadwalText = if (agenda.isRutinan) {
        "Tiap ${formatHariRutinan(agenda.hariRutinan)} • ${timeFmt.format(Date(agenda.tanggalTimestamp))}"
    } else {
        dateFmt.format(Date(agenda.tanggalTimestamp))
    }

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = agenda.isSelesai,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = agenda.judul,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (agenda.isSelesai) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (agenda.isSelesai) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (agenda.isRutinan) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "RUTIN",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = if (agenda.kategori.equals("PRIBADI", true)) "(pribadi)" else agenda.kategori.uppercase(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = jadwalText,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (agenda.catatan.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = agenda.catatan,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit Agenda",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus Agenda",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgendaFormDialog(
    existing: AgendaEntity?,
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
                ?: setOf(Calendar.MONDAY)
        )
    }
    var selectedTanggalMillis by remember {
        mutableLongStateOf(
            existing?.tanggalTimestamp
                ?: Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 8)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis
        )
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
            Text(
                text = if (isEdit) "Edit Agenda" else "Tambah Agenda Baru",
                fontWeight = FontWeight.Bold
            )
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
                    placeholder = { Text("Contoh: Olahraga Pagi / UH Fisika") },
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

                // Switch Rutinan Mingguan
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
                            Text(
                                text = "Rutinan Mingguan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Otomatis berulang di hari yang dipilih",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isRutinan,
                            onCheckedChange = { isRutinan = it }
                        )
                    }
                }

                if (isRutinan) {
                    Text("Pilih Hari Rutinan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HARI_OPTIONS.forEach { (dayConst, label) ->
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

                    Text("Jam Rutinan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = timeFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp)
                    }
                } else {
                    Text("Tanggal & Jam", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}