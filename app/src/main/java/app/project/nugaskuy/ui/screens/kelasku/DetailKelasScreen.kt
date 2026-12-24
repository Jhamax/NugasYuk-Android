package app.project.nugaskuy.ui.screens.kelasku

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.ui.components.KelasColorOption
import app.project.nugaskuy.ui.components.KelasLogoBox
import app.project.nugaskuy.ui.components.exportCatatanToPdfAndShare
import app.project.nugaskuy.ui.theme.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

private data class PendingEditKelasData(
    val semester: String,
    val namaKelas: String,
    val namaDosen: String,
    val iconName: String,
    val logoUri: String?,
    val warnaLabel: String,
    val jadwalHari: Int?,
    val jadwalJamMulai: String?,
    val jadwalJamSelesai: String?,
    val ruangan: String?,
    val reminderKelasAktif: Boolean
)

private data class PendingEditTugasData(
    val existing: TugasEntity,
    val judul: String,
    val deskripsi: String,
    val prioritas: String,
    val deadline: Long,
    val pdfUri: String?,
    val pdfName: String?,
    val driveUrl: String?,
    val imageUri: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailKelasScreen(
    onBack: () -> Unit,
    onOpenCatatanDetail: (kelasId: Int, catatanId: Int) -> Unit,
    onOpenCatatanEditor: (kelasId: Int, catatanId: Int?) -> Unit,
    viewModel: DetailKelasViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val kelas = state.kelas

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onBack()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }

    var showEditKelasSheet by remember { mutableStateOf(false) }
    var pendingEditKelas by remember { mutableStateOf<PendingEditKelasData?>(null) }
    var showConfirmToggleStatusKelas by remember { mutableStateOf(false) }
    var showConfirmDeleteKelas by remember { mutableStateOf(false) }

    var tugasFormTarget by remember { mutableStateOf<Pair<Boolean, TugasEntity?>>(false to null) }
    var pendingEditTugas by remember { mutableStateOf<PendingEditTugasData?>(null) }
    var tugasToDelete by remember { mutableStateOf<TugasEntity?>(null) }
    var catatanToDelete by remember { mutableStateOf<CatatanEntity?>(null) }

    if (showEditKelasSheet && kelas != null) {
        KelasFormBottomSheet(
            existingKelas = kelas,
            isDark = state.isDarkMode,
            onDismiss = { showEditKelasSheet = false },
            onSave = { sem, nama, dosen, icon, logoUri, warna, hari, jamMulai, jamSelesai, ruangan, reminderAktif ->
                showEditKelasSheet = false
                pendingEditKelas = PendingEditKelasData(
                    sem, nama, dosen, icon, logoUri, warna,
                    hari, jamMulai, jamSelesai, ruangan, reminderAktif
                )
            }
        )
    }

    pendingEditKelas?.let { data ->
        AlertDialog(
            onDismissRequest = { pendingEditKelas = null },
            title = { Text("Simpan Perubahan Kelas?", fontWeight = FontWeight.Bold) },
            text = { Text("Perubahan pada informasi mata kuliah \"${data.namaKelas}\" akan diperbarui.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateKelas(
                        data.semester,
                        data.namaKelas,
                        data.namaDosen,
                        data.iconName,
                        data.logoUri,
                        data.warnaLabel,
                        data.jadwalHari,
                        data.jadwalJamMulai,
                        data.jadwalJamSelesai,
                        data.ruangan,
                        data.reminderKelasAktif
                    )
                    pendingEditKelas = null
                }) { Text("Ya, Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingEditKelas = null }) { Text("Batal") }
            }
        )
    }

    if (showConfirmToggleStatusKelas && kelas != null) {
        val nextStatusText = if (kelas.isAktif) "Selesai" else "Aktif"
        AlertDialog(
            onDismissRequest = { showConfirmToggleStatusKelas = false },
            title = { Text("Ubah Status Kelas?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin mengubah status kelas \"${kelas.namaKelas}\" menjadi $nextStatusText?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.toggleStatusKelas()
                    showConfirmToggleStatusKelas = false
                }) { Text("Ya, Ubah") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmToggleStatusKelas = false }) { Text("Batal") }
            }
        )
    }

    if (showConfirmDeleteKelas && kelas != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteKelas = false },
            title = { Text("Hapus Kelas?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Kelas \"${kelas.namaKelas}\" beserta seluruh tugas dan catatannya akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteKelas = false
                        viewModel.hapusKelas()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus Permanen") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteKelas = false }) { Text("Batal") }
            }
        )
    }

    if (tugasFormTarget.first) {
        TugasFormDialog(
            existing = tugasFormTarget.second,
            onDismiss = { tugasFormTarget = false to null },
            onSave = { judul, desc, prio, deadline, pdfUri, pdfName, driveUrl, imageUri ->
                val existingTugas = tugasFormTarget.second
                tugasFormTarget = false to null
                if (existingTugas == null) {
                    viewModel.tambahTugas(judul, desc, prio, deadline, pdfUri, pdfName, driveUrl, imageUri)
                } else {
                    pendingEditTugas = PendingEditTugasData(
                        existingTugas, judul, desc, prio, deadline, pdfUri, pdfName, driveUrl, imageUri
                    )
                }
            }
        )
    }

    pendingEditTugas?.let { data ->
        AlertDialog(
            onDismissRequest = { pendingEditTugas = null },
            title = { Text("Simpan Perubahan Tugas?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin memperbarui tugas \"${data.judul}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.editTugas(
                        data.existing,
                        data.judul,
                        data.deskripsi,
                        data.prioritas,
                        data.deadline,
                        data.pdfUri,
                        data.pdfName,
                        data.driveUrl,
                        data.imageUri
                    )
                    pendingEditTugas = null
                }) { Text("Ya, Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingEditTugas = null }) { Text("Batal") }
            }
        )
    }

    tugasToDelete?.let { tugas ->
        AlertDialog(
            onDismissRequest = { tugasToDelete = null },
            title = { Text("Hapus Tugas?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Tugas \"${tugas.judulTugas}\" akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.hapusTugas(tugas)
                        tugasToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { tugasToDelete = null }) { Text("Batal") }
            }
        )
    }

    catatanToDelete?.let { catatan ->
        AlertDialog(
            onDismissRequest = { catatanToDelete = null },
            title = { Text("Hapus Catatan?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Catatan \"${catatan.judulCatatan}\" akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.hapusCatatan(catatan)
                        catatanToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { catatanToDelete = null }) { Text("Batal") }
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
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        text = { Text("Edit Kelas") },
                        onClick = {
                            showMenu = false
                            showEditKelasSheet = true
                        }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                if (kelas?.isAktif == true) Icons.Outlined.CheckCircle else Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = {
                            Text(if (kelas?.isAktif == true) "Tandai Kelas Selesai" else "Aktifkan Kembali")
                        },
                        onClick = {
                            showMenu = false
                            showConfirmToggleStatusKelas = true
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = { Text("Hapus Kelas", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            showConfirmDeleteKelas = true
                        }
                    )
                }
            }
        }

        // INFO HEADER KELAS
        if (kelas != null) {
            val statusLabel = if (kelas.isAktif) "Aktif" else "Selesai"
            val statusColor = if (kelas.isAktif) LabelGreen else LabelBlue
            val statusBg = if (kelas.isAktif) {
                if (state.isDarkMode) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg
            } else {
                if (state.isDarkMode) LabelBlue.copy(alpha = 0.22f) else LabelBlueBg
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    KelasLogoBox(
                        iconName = kelas.iconName,
                        logoUri = kelas.logoUri,
                        warnaLabel = kelas.warnaLabel,
                        isDark = state.isDarkMode,
                        boxSize = 54.dp,
                        iconSize = 26.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = kelas.namaKelas,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(shape = CircleShape, color = statusBg) {
                                Text(
                                    text = "($statusLabel)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = kelas.namaDosen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = kelas.semester,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Info Jadwal Kelas & Status Reminder
                        val namaHari = getNamaHari(kelas.jadwalHari)
                        if (namaHari != null || !kelas.jadwalJamMulai.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                val jadwalText = buildString {
                                    if (namaHari != null) append(namaHari)
                                    if (!kelas.jadwalJamMulai.isNullOrBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(kelas.jadwalJamMulai)
                                        if (!kelas.jadwalJamSelesai.isNullOrBlank()) append(" - ${kelas.jadwalJamSelesai}")
                                    }
                                    if (!kelas.ruangan.isNullOrBlank()) append(" (${kelas.ruangan})")
                                }
                                Text(
                                    text = jadwalText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (kelas.reminderKelasAktif) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Pengingat aktif",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progres Penyelesaian Tugas",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${state.progressPercent}% Tuntas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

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

        // TAB SELECTOR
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
                onTambahTugas = { tugasFormTarget = true to null },
                onEditTugas = { tugasFormTarget = true to it },
                onToggleTugas = viewModel::toggleTugasSelesai,
                onRequestDeleteTugas = { tugasToDelete = it }
            )
        } else {
            val (accent, bg) = KelasColorOption.getStyle(kelas?.warnaLabel ?: "BLUE", state.isDarkMode)
            val currentKelasId = kelas?.id ?: 0
            CatatanTabContent(
                catatanList = state.catatanList,
                kelasLabel = kelas?.namaKelas ?: "Mata Kuliah",
                accentColor = accent,
                bgColor = bg,
                onTambahCatatan = { onOpenCatatanEditor(currentKelasId, null) },
                onViewCatatan = { onOpenCatatanDetail(currentKelasId, it.id) },
                onEditCatatan = { onOpenCatatanEditor(currentKelasId, it.id) },
                onRequestDeleteCatatan = { catatanToDelete = it }
            )
        }
    }
}

@Composable
private fun DaftarTugasTabContent(
    tugasList: List<TugasEntity>,
    isDark: Boolean,
    onTambahTugas: () -> Unit,
    onEditTugas: (TugasEntity) -> Unit,
    onToggleTugas: (TugasEntity) -> Unit,
    onRequestDeleteTugas: (TugasEntity) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) }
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
            items(items = displayed, key = { it.id }) { tugas ->
                TugasDetailCard(
                    tugas = tugas,
                    isDark = isDark,
                    onToggle = { onToggleTugas(tugas) },
                    onEdit = { onEditTugas(tugas) },
                    onDelete = { onRequestDeleteTugas(tugas) }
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
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")) }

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
        onClick = onEdit,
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

                // Badge Status/Prioritas
                Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Informasi Tanggal & Jam (1 baris rapi)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (tugas.isSelesai) Icons.Outlined.CheckCircleOutline else Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (tugas.isSelesai) LabelGreen
                        else if (tugas.prioritas == "HIGH") LabelRed
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (tugas.isSelesai) {
                            "Dikumpulkan ${dateFmt.format(Date(tugas.completedTimestamp ?: System.currentTimeMillis()))}"
                        } else {
                            "Tenggat: ${dateFmt.format(Date(tugas.deadlineTimestamp))}"
                        },
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (tugas.isSelesai) LabelGreen
                        else if (tugas.prioritas == "HIGH") LabelRed
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Chip Lampiran PDF / Gambar / Link Drive
                if (!tugas.pdfUri.isNullOrBlank() || !tugas.imageUri.isNullOrBlank() || !tugas.driveUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!tugas.pdfUri.isNullOrBlank()) {
                            Surface(
                                onClick = { openTugasPdf(context, tugas.pdfUri, tugas.pdfName) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tugas.pdfName ?: "Lampiran PDF",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 100.dp)
                                    )
                                }
                            }
                        }
                        if (!tugas.imageUri.isNullOrBlank()) {
                            Surface(
                                onClick = { openTugasImage(context, tugas.imageUri) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Gambar",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                        if (!tugas.driveUrl.isNullOrBlank()) {
                            Surface(
                                onClick = { openDriveLink(context, tugas.driveUrl) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Link Drive",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit Tugas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus Tugas",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatatanTabContent(
    catatanList: List<CatatanEntity>,
    kelasLabel: String,
    accentColor: Color,
    bgColor: Color,
    onTambahCatatan: () -> Unit,
    onViewCatatan: (CatatanEntity) -> Unit,
    onEditCatatan: (CatatanEntity) -> Unit,
    onRequestDeleteCatatan: (CatatanEntity) -> Unit
) {
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")) }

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
            items(items = catatanList, key = { it.id }) { catatan ->
                val imgCount = catatan.imageUris.split("|").count { it.isNotBlank() }
                val fileCount = catatan.fileAttachments.split("|").count { it.isNotBlank() }

                Surface(
                    onClick = { onViewCatatan(catatan) },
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        exportCatatanToPdfAndShare(
                                            context = context,
                                            catatan = catatan,
                                            kategoriLabel = kelasLabel
                                        )
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = "Ekspor ke PDF",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onEditCatatan(catatan) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit Catatan",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onRequestDeleteCatatan(catatan) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus Catatan",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (catatan.isiCatatan.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = catatan.isiCatatan,
                                fontSize = 13.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 19.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFmt.format(Date(catatan.updatedAt)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = accentColor
                            )

                            if (imgCount > 0 || fileCount > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (imgCount > 0) {
                                        Text(
                                            text = "🖼 $imgCount foto",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (fileCount > 0) {
                                        Text(
                                            text = "📎 $fileCount file",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TugasFormDialog(
    existing: TugasEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String?, String?, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val isEdit = existing != null
    var judul by remember { mutableStateOf(existing?.judulTugas ?: "") }
    var deskripsi by remember { mutableStateOf(existing?.deskripsi ?: "") }
    var prioritas by remember { mutableStateOf(existing?.prioritas ?: "HIGH") }
    var pdfUri by remember { mutableStateOf(existing?.pdfUri) }
    var pdfName by remember { mutableStateOf(existing?.pdfName) }
    var imageUri by remember { mutableStateOf(existing?.imageUri) }
    var driveUrl by remember { mutableStateOf(existing?.driveUrl ?: "") }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val saved = copyPdfToInternalStorage(context, uri)
            if (saved != null) {
                pdfUri = saved.first
                pdfName = saved.second
            } else {
                Toast.makeText(context, "Gagal memuat file PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = copyImageToInternalStorage(context, uri)
            if (savedPath != null) {
                imageUri = savedPath
            } else {
                Toast.makeText(context, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val initialCal = remember(existing) {
        Calendar.getInstance().apply {
            if (existing != null) {
                timeInMillis = existing.deadlineTimestamp
            } else {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
            }
        }
    }

    var selectedDeadlineMillis by remember { mutableLongStateOf(initialCal.timeInMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val fullDateFmt = remember { SimpleDateFormat("EEEE, dd MMM yyyy • HH:mm", Locale("id", "ID")) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDeadlineMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val pickedDateUtc = datePickerState.selectedDateMillis
                    if (pickedDateUtc != null) {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedDateUtc
                        }
                        val localCal = Calendar.getInstance().apply {
                            timeInMillis = selectedDeadlineMillis
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }
                        selectedDeadlineMillis = localCal.timeInMillis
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
        val currentCal = Calendar.getInstance().apply { timeInMillis = selectedDeadlineMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Tenggat", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val updatedCal = Calendar.getInstance().apply {
                        timeInMillis = selectedDeadlineMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                    }
                    selectedDeadlineMillis = updatedCal.timeInMillis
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
                text = if (isEdit) "Edit Tugas" else "Tambah Tugas Baru",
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
                    label = { Text("Judul Tugas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Deskripsi / Modul (Opsional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Prioritas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { prio ->
                        FilterChip(
                            selected = prioritas == prio,
                            onClick = { prioritas = prio },
                            label = { Text(prio, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // 1. Pilihan Tanggal & Jam
                Text("Tenggat Waktu (Tanggal & Jam)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tanggal", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Jam", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }

                // 2. Opsi Cepat (1 Baris Rapi)
                Text("Opsi Cepat:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Hari ini", 1 to "Besok", 3 to "+3 hari", 7 to "+7 hari").forEach { (days, lbl) ->
                        Surface(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_MONTH, days)
                                    set(Calendar.HOUR_OF_DAY, 23)
                                    set(Calendar.MINUTE, 59)
                                }
                                selectedDeadlineMillis = cal.timeInMillis
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }

                // 3. Informasi Tenggat Waktu Terpilih
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Tenggat Waktu Terpilih:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = fullDateFmt.format(Date(selectedDeadlineMillis)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 4. Lampiran PDF, Gambar & Link Google Drive
                Text("Lampiran (Opsional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                if (pdfUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lampirkan File PDF", fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pdfName ?: "File PDF",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    pdfUri = null
                                    pdfName = null
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Hapus PDF",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                val imageBitmap = remember(imageUri) {
                    imageUri?.let { path ->
                        val file = File(path)
                        if (file.exists()) {
                            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                        } else null
                    }
                }

                if (imageUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lampirkan Gambar", fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (imageBitmap != null) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Preview gambar tugas",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Gambar terlampir",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { imageUri = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Hapus Gambar",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = driveUrl,
                    onValueChange = { driveUrl = it },
                    label = { Text("Link Google Drive (Opsional)") },
                    placeholder = { Text("https://drive.google.com/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        judul,
                        deskripsi,
                        prioritas,
                        selectedDeadlineMillis,
                        pdfUri,
                        pdfName,
                        driveUrl.trim().takeIf { it.isNotBlank() },
                        imageUri
                    )
                },
                enabled = judul.isNotBlank()
            ) {
                Text(if (isEdit) "Simpan" else "Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun copyPdfToInternalStorage(context: Context, uri: Uri): Pair<String, String>? {
    return try {
        var displayName = "Lampiran_${System.currentTimeMillis()}.pdf"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) {
                displayName = cursor.getString(nameIdx) ?: displayName
            }
        }
        val dir = File(context.filesDir, "note_files").apply { mkdirs() }
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(dir, "tugas_${System.currentTimeMillis()}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null

        destFile.absolutePath to displayName
    } catch (_: Exception) {
        null
    }
}

private fun copyImageToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "note_files").apply { mkdirs() }
        val destFile = File(dir, "tugas_img_${System.currentTimeMillis()}.jpg")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null

        destFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

private fun openTugasPdf(context: Context, path: String, name: String?) {
    try {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "File PDF tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Buka ${name ?: "PDF"} dengan"))
    } catch (_: Exception) {
        Toast.makeText(context, "Tidak ada aplikasi pembuka PDF", Toast.LENGTH_SHORT).show()
    }
}

private fun openTugasImage(context: Context, path: String) {
    try {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "File gambar tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Buka gambar dengan"))
    } catch (_: Exception) {
        Toast.makeText(context, "Tidak ada aplikasi pembuka gambar", Toast.LENGTH_SHORT).show()
    }
}

private fun openDriveLink(context: Context, url: String) {
    try {
        val fixedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fixedUrl))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Link tidak valid atau tidak dapat dibuka", Toast.LENGTH_SHORT).show()
    }
}
