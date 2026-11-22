package com.kel3.nugasyuk.ui.screens.kelasku

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kel3.nugasyuk.data.local.entity.CatatanEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.ui.components.KelasColorOption
import com.kel3.nugasyuk.ui.components.KelasIconOption
import com.kel3.nugasyuk.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailKelasScreen(
    onBack: () -> Unit,
    viewModel: DetailKelasViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val kelas = state.kelas

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onBack()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daftar Tugas, 1 = Catatan
    var showMenu by remember { mutableStateOf(false) }
    var showTambahTugasDialog by remember { mutableStateOf(false) }
    var editingCatatan by remember { mutableStateOf<Pair<Boolean, CatatanEntity?>>(false to null) }

    if (showTambahTugasDialog) {
        TambahTugasDialog(
            onDismiss = { showTambahTugasDialog = false },
            onSave = { judul, desc, prio, deadline ->
                viewModel.tambahTugas(judul, desc, prio, deadline)
                showTambahTugasDialog = false
            }
        )
    }

    if (editingCatatan.first) {
        CatatanDialog(
            existing = editingCatatan.second,
            onDismiss = { editingCatatan = false to null },
            onSave = { judul, isi ->
                viewModel.simpanCatatan(editingCatatan.second, judul, isi)
                editingCatatan = false to null
            },
            onDelete = editingCatatan.second?.let { cat ->
                {
                    viewModel.hapusCatatan(cat)
                    editingCatatan = false to null
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Detail Kelas",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Opsi",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(if (kelas?.isAktif == true) "Tandai Kelas Selesai" else "Aktifkan Kembali")
                        },
                        onClick = {
                            viewModel.toggleStatusKelas()
                            showMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus Kelas", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            viewModel.hapusKelas()
                        }
                    )
                }
            }
        }

        // INFO HEADER KELAS
        if (kelas != null) {
            val (accent, bg) = KelasColorOption.getStyle(kelas.warnaLabel, state.isDarkMode)
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = KelasIconOption.fromKey(kelas.iconName),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = kelas.namaKelas,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = kelas.semester,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = kelas.namaDosen,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${state.progressPercent}% Tuntas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { state.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // TAB SELECTOR (Daftar Tugas | Catatan)
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        "Daftar Tugas",
                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        "Catatan",
                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                    )
                }
            )
        }

        // KONTEN TAB
        if (selectedTab == 0) {
            DaftarTugasTabContent(
                tugasList = state.tugasList,
                isDark = state.isDarkMode,
                onTambahTugas = { showTambahTugasDialog = true },
                onToggleTugas = viewModel::toggleTugasSelesai,
                onDeleteTugas = viewModel::hapusTugas
            )
        } else {
            val (accent, bg) = KelasColorOption.getStyle(kelas?.warnaLabel ?: "BLUE", state.isDarkMode)
            CatatanTabContent(
                catatanList = state.catatanList,
                accentColor = accent,
                bgColor = bg,
                onTambahCatatan = { editingCatatan = true to null },
                onEditCatatan = { editingCatatan = true to it }
            )
        }
    }
}

@Composable
private fun DaftarTugasTabContent(
    tugasList: List<TugasEntity>,
    isDark: Boolean,
    onTambahTugas: () -> Unit,
    onToggleTugas: (TugasEntity) -> Unit,
    onDeleteTugas: (TugasEntity) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Belum, 2 = Selesai
    val belumList = tugasList.filter { !it.isSelesai }
    val selesaiList = tugasList.filter { it.isSelesai }

    val displayed = when (filterIndex) {
        1 -> belumList
        2 -> selesaiList
        else -> tugasList
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tugas kelas",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FilledTonalButton(
                    onClick = onTambahTugas,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // CHIP FILTER: Semua | Belum | Selesai
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf(
                    "Semua (${tugasList.size})",
                    "Belum (${belumList.size})",
                    "Selesai (${selesaiList.size})"
                )
                chips.forEachIndexed { index, label ->
                    val selected = filterIndex == index
                    Surface(
                        onClick = { filterIndex = index },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) else null
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                Text(
                    text = "Belum ada tugas di kategori ini. Klik '+ Tambah' untuk membuat tugas baru.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(displayed, key = { it.id }) { tugas ->
                TugasDetailCard(
                    tugas = tugas,
                    isDark = isDark,
                    onToggle = { onToggleTugas(tugas) },
                    onDelete = { onDeleteTugas(tugas) }
                )
            }
        }

        if (tugasList.isNotEmpty()) {
            item {
                Text(
                    text = "${selesaiList.size} dari ${tugasList.size} tugas selesai. Semangat terus!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TugasDetailCard(
    tugas: TugasEntity,
    isDark: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")) }
    val dateOnlyFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }

    val (badgeText, badgeColor, badgeBg) = if (tugas.isSelesai) {
        Triple(
            "✓ Selesai",
            LabelGreen,
            if (isDark) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg
        )
    } else {
        when (tugas.prioritas) {
            "HIGH" -> Triple("! High", LabelRed, if (isDark) LabelRed.copy(alpha = 0.22f) else LabelRedBg)
            "LOW" -> Triple("! Low", LabelBlue, if (isDark) LabelBlue.copy(alpha = 0.22f) else LabelBlueBg)
            else -> Triple("! Medium", LabelYellow, if (isDark) LabelYellow.copy(alpha = 0.22f) else LabelYellowBg)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = tugas.isSelesai,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tugas.judulTugas,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (tugas.isSelesai) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (tugas.isSelesai) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (tugas.deskripsi.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tugas.deskripsi,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (!tugas.isSelesai && tugas.prioritas == "HIGH") LabelRed
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (tugas.isSelesai) {
                            "Dikumpulkan ${dateOnlyFmt.format(Date(tugas.completedTimestamp ?: System.currentTimeMillis()))}"
                        } else {
                            dateFmt.format(Date(tugas.deadlineTimestamp))
                        },
                        fontSize = 11.sp,
                        color = if (!tugas.isSelesai && tugas.prioritas == "HIGH") LabelRed
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus Tugas",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CatatanTabContent(
    catatanList: List<CatatanEntity>,
    accentColor: Color,
    bgColor: Color,
    onTambahCatatan: () -> Unit,
    onEditCatatan: (CatatanEntity) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Catatan kelas",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "${catatanList.size} catatan",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onTambahCatatan,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (catatanList.isEmpty()) {
            item {
                Text(
                    text = "Belum ada catatan materi untuk kelas ini. Klik '+ Tambah' untuk mulai mencatat.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(catatanList, key = { it.id }) { catatan ->
                Surface(
                    onClick = { onEditCatatan(catatan) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = catatan.judulCatatan,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit Catatan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = catatan.isiCatatan,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = dateFmt.format(Date(catatan.createdAt)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TambahTugasDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long) -> Unit
) {
    var judul by remember { mutableStateOf("") }
    var deskripsi by remember { mutableStateOf("") }
    var prioritas by remember { mutableStateOf("HIGH") }
    var hariKeDepan by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Tugas Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Tugas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Deskripsi / Modul (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Prioritas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { prio ->
                        FilterChip(
                            selected = prioritas == prio,
                            onClick = { prioritas = prio },
                            label = { Text(prio, fontSize = 11.sp) }
                        )
                    }
                }
                Text("Tenggat Waktu", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Hari Ini", 1 to "H-1", 3 to "3 Hari", 7 to "7 Hari").forEach { (days, lbl) ->
                        FilterChip(
                            selected = hariKeDepan == days,
                            onClick = { hariKeDepan = days },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val deadline = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(hariKeDepan.toLong())
                    onSave(judul, deskripsi, prioritas, deadline)
                },
                enabled = judul.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun CatatanDialog(
    existing: CatatanEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var judul by remember { mutableStateOf(existing?.judulCatatan ?: "") }
    var isi by remember { mutableStateOf(existing?.isiCatatan ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Tambah Catatan" else "Edit Catatan",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = isi,
                    onValueChange = { isi = it },
                    label = { Text("Isi Ringkasan Materi") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(judul, isi) },
                enabled = judul.isNotBlank() && isi.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Hapus", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        }
    )
}